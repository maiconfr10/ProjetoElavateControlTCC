package com.elevatecontrol.backend.service;
import com.elevatecontrol.backend.api.ApiModels.*;
import com.elevatecontrol.backend.domain.*;
import com.elevatecontrol.backend.repository.*;
import com.elevatecontrol.backend.security.ScopeService;
import com.elevatecontrol.backend.support.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
public class ClienteService {
 private final ClienteRepository repo;private final PredioRepository predios;private final ElevadorRepository elevators;
 private final ScopeService scope;private final AuditService audit;
 public ClienteService(ClienteRepository r,PredioRepository p,ElevadorRepository e,ScopeService s,AuditService a){
   repo=r;predios=p;elevators=e;scope=s;audit=a;
 }
 @Transactional(readOnly=true)public List<ClienteDto> list(){scope.requireAdmin();return repo.findAll().stream().map(Mapper::client).toList();}
 @Transactional(readOnly=true)public List<ClienteNome> nomesVisiveis(){
   var u=scope.current();
   if(scope.admin(u))return repo.findAll().stream().filter(Cliente::getAtivo).map(c->new ClienteNome(c.getId(),c.getNome())).toList();
   var ids=scope.buildingIds(u);
   return scope.prediosVisiveis(u).stream().filter(p->ids.contains(p.getId()))
     .map(Predio::getClienteId).distinct().map(repo::findById).filter(Optional::isPresent)
     .map(Optional::get).filter(Cliente::getAtivo).map(c->new ClienteNome(c.getId(),c.getNome())).toList();
 }
 @Transactional(readOnly=true)public ClienteDto get(String id){scope.requireAdmin();return Mapper.client(existing(id));}
 private Cliente existing(String id){return repo.findById(id).orElseThrow(()->ApiException.notFound("Cliente"));}
 private static void fill(Cliente c,CriarCliente req){
   c.setNome(req.nome().trim());c.setDocumento(req.documento().trim());
   c.setContato(req.contato().trim());c.setEmail(req.email().trim());c.setTelefone(req.telefone().trim());
 }
 private void checkDocumento(String documento,String excludingId){
   repo.findAll().stream().filter(c->c.getDocumento().equalsIgnoreCase(documento.trim())&&!c.getId().equals(excludingId))
     .findFirst().ifPresent(c->{throw ApiException.conflict("Documento ja cadastrado.");});
 }
 @Transactional public ClienteDto create(CriarCliente req){
   scope.requireAdmin();checkDocumento(req.documento(),"");
   Cliente c=new Cliente();c.setId(Ids.next("CLI"));fill(c,req);c.setAtivo(true);
   repo.save(c);audit.record("CRIAR","Cliente",c.getId());return Mapper.client(c);
 }
 /** Cadastro unico: cliente, seu predio inicial e os elevadores; rollback integral em falhas. */
 @Transactional public ClienteCompletoDto createComplete(CriarClienteCompleto req){
   scope.requireAdmin();
   if(req.elevadores()==null||req.elevadores().isEmpty()||req.elevadores().size()>20)
     throw ApiException.bad("Informe de 1 a 20 elevadores.");
   var seen=new HashSet<String>();
   for(var e:req.elevadores()){
     if(e==null||e.identificacao()==null||e.identificacao().isBlank()||e.marca()==null||e.marca().isBlank()||e.modelo()==null||e.modelo().isBlank())
       throw ApiException.bad("Preencha identificacao, marca e modelo de todos os elevadores.");
     if(!seen.add(e.identificacao().trim().toLowerCase(Locale.ROOT)))throw ApiException.bad("Identificacao duplicada no mesmo predio.");
   }
   ClienteDto client=create(req.cliente());
   Predio p=new Predio();p.setId(Ids.next("PRD"));p.setClienteId(client.id());
   p.setNome(req.predio().nome().trim());p.setEndereco(req.predio().endereco().trim());p.setNomeResponsavel(req.predio().nomeResponsavel().trim());
   predios.save(p);audit.record("CRIAR","Predio",p.getId());
   List<ElevadorDto> created=new ArrayList<>();
   for(var data:req.elevadores()){
     Elevador elev=new Elevador();elev.setId(Ids.next("ELV"));elev.setPredioId(p.getId());
     elev.setIdentificacao(data.identificacao().trim());elev.setMarca(data.marca().trim());elev.setModelo(data.modelo().trim());
     elev.setStatus("Operacional");elev.setPendencia("");elevators.save(elev);
     audit.record("CRIAR","Elevador",elev.getId());created.add(Mapper.elevator(elev));
   }
   return new ClienteCompletoDto(client,Mapper.building(p),created);
 }
 @Transactional public ClienteDto update(String id,CriarCliente req){
   scope.requireAdmin();Cliente c=existing(id);checkDocumento(req.documento(),id);
   fill(c,req);repo.save(c);audit.record("EDITAR","Cliente",id);return Mapper.client(c);
 }
 /** Exclusao logica: mantem vinculos, historicos e relatorios no banco. */
 @Transactional public void deactivate(String id){
   scope.requireAdmin();Cliente c=existing(id);
   if(!c.getAtivo())return;
   c.setAtivo(false);repo.save(c);audit.record("DESATIVAR","Cliente",id);
 }
 @Transactional public ClienteDto reactivate(String id){
   scope.requireAdmin();Cliente c=existing(id);c.setAtivo(true);repo.save(c);
   audit.record("REATIVAR","Cliente",id);return Mapper.client(c);
 }
}
