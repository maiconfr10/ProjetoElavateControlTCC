package com.elevatecontrol.backend.service;
import com.elevatecontrol.backend.api.ApiModels.*;
import com.elevatecontrol.backend.domain.*;
import com.elevatecontrol.backend.repository.*;
import com.elevatecontrol.backend.security.ScopeService;
import com.elevatecontrol.backend.support.*;
import java.security.SecureRandom;
import java.util.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
public class UsuarioService {
 private final UsuarioRepository repo;private final ClienteRepository clients;private final ChamadoRepository tickets;
 private final ScopeService scope;private final AuditService audit;private final PasswordEncoder encoder;
 public UsuarioService(UsuarioRepository r,ClienteRepository c,ChamadoRepository t,ScopeService s,AuditService a,PasswordEncoder p){repo=r;clients=c;tickets=t;scope=s;audit=a;encoder=p;}
 @Transactional(readOnly=true)public List<UsuarioDto> list(){scope.requireAdmin();return repo.findAll().stream().map(Mapper::user).toList();}
 @Transactional(readOnly=true)public UsuarioDto get(String id){scope.requireAdmin();return Mapper.user(repo.findById(id).orElseThrow(()->ApiException.notFound("Usuario")));}
 @Transactional public UsuarioCriado create(CriarUsuario req){
   scope.requireAdmin();
   if(!Set.of("admin","tecnico","cliente").contains(req.perfil()))throw ApiException.bad("Perfil invalido.");
   String email=req.email().trim().toLowerCase(Locale.ROOT);
   if(repo.existsByEmailIgnoreCase(email))throw ApiException.conflict("E-mail ja cadastrado.");
   if("cliente".equals(req.perfil())){
      if(req.clienteId()==null)throw ApiException.bad("ClienteId obrigatorio para perfil cliente.");
      clients.findById(req.clienteId()).filter(Cliente::getAtivo).orElseThrow(()->ApiException.bad("Cliente inativo ou inexistente."));
   }else if(req.clienteId()!=null&&!req.clienteId().isBlank())throw ApiException.bad("Somente perfil cliente pode informar clienteId.");
   String temporary=req.senhaInicial()==null||req.senhaInicial().isBlank()?password():req.senhaInicial();
   if(temporary.length()<12)throw ApiException.bad("Senha inicial requer ao menos 12 caracteres.");
   Usuario u=new Usuario();u.setId(Ids.next("USR"));u.setNome(req.nome().trim());u.setEmail(email);u.setPerfil(req.perfil());u.setRegistro(req.registro());
   u.setClienteId("cliente".equals(req.perfil())?req.clienteId():null);u.setSenhaHash(encoder.encode(temporary));u.setAtivo(true);u.setTrocaSenhaObrigatoria(true);
   repo.save(u);audit.record("CRIAR","Usuario",u.getId());
   return new UsuarioCriado(u.getId(),u.getNome(),u.getEmail(),u.getPerfil(),u.getRegistro(),u.getClienteId(),temporary);
 }
 private static String password(){byte[] raw=new byte[18];new SecureRandom().nextBytes(raw);return Base64.getUrlEncoder().withoutPadding().encodeToString(raw);}
 private void validateRole(String role,String clienteId){
   if(!Set.of("admin","tecnico","cliente").contains(role))throw ApiException.bad("Perfil invalido.");
   if("cliente".equals(role)){
     if(clienteId==null||clienteId.isBlank())throw ApiException.bad("Vincule um cliente ao usuario.");
     clients.findById(clienteId).filter(Cliente::getAtivo).orElseThrow(()->ApiException.bad("Cliente vinculado inativo ou inexistente."));
   }else if(clienteId!=null&&!clienteId.isBlank())throw ApiException.bad("Somente perfil cliente aceita vinculo com cliente.");
 }
 private void checkAdminSafety(Usuario target,String nextRole,boolean nextActive){
   var actor=scope.current();
   if(target.getId().equals(actor.getId()) && (!nextActive || !"admin".equals(nextRole)))
     throw ApiException.bad("Nao e permitido remover seu proprio acesso administrativo.");
   if("admin".equals(target.getPerfil())&&target.getAtivo() && (!"admin".equals(nextRole)||!nextActive)){
     long other=repo.findByPerfil("admin").stream().filter(u->u.getAtivo()&&!u.getId().equals(target.getId())).count();
     if(other==0)throw ApiException.bad("Nao e permitido desativar o ultimo administrador ativo.");
   }
 }
 private void checkAssignments(Usuario target,String nextRole,boolean nextActive){
   if("tecnico".equals(target.getPerfil()) && (!"tecnico".equals(nextRole)||!nextActive) &&
      tickets.findByTecnicoId(target.getId()).stream().anyMatch(c->!"Concluído".equals(c.getStatus())))
     throw ApiException.conflict("Reatribua os chamados pendentes antes de alterar o tecnico.");
 }
 @Transactional public UsuarioDto update(String id,AtualizarUsuario req){
   scope.requireAdmin();Usuario u=repo.findById(id).orElseThrow(()->ApiException.notFound("Usuario"));
   validateRole(req.perfil(),req.clienteId());checkAdminSafety(u,req.perfil(),u.getAtivo());checkAssignments(u,req.perfil(),u.getAtivo());
   String email=req.email().trim().toLowerCase(Locale.ROOT);
   if(u.getId().equals(scope.current().getId()) && !email.equals(u.getEmail()))
     throw ApiException.bad("Altere seu proprio e-mail em Minha Conta para manter a sessao consistente.");
   repo.findByEmailIgnoreCase(email).filter(other->!other.getId().equals(id))
     .ifPresent(other->{throw ApiException.conflict("E-mail ja cadastrado.");});
   u.setNome(req.nome().trim());u.setEmail(email);u.setPerfil(req.perfil());
   u.setClienteId("cliente".equals(req.perfil())?req.clienteId():null);
   u.setRegistro("tecnico".equals(req.perfil())?req.registro():null);
   repo.save(u);audit.record("EDITAR","Usuario",id);return Mapper.user(u);
 }
 @Transactional public UsuarioDto setActivity(String id,boolean active){
   scope.requireAdmin();Usuario u=repo.findById(id).orElseThrow(()->ApiException.notFound("Usuario"));
   checkAdminSafety(u,u.getPerfil(),active);checkAssignments(u,u.getPerfil(),active);
   if(active&&"cliente".equals(u.getPerfil()))validateRole(u.getPerfil(),u.getClienteId());
   u.setAtivo(active);repo.save(u);audit.record(active?"REATIVAR":"DESATIVAR","Usuario",id);
   return Mapper.user(u);
 }
}
