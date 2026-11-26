package com.elevatecontrol.backend.service;

import com.elevatecontrol.backend.domain.*;
import com.elevatecontrol.backend.repository.*;
import com.elevatecontrol.backend.security.ScopeService;
import com.elevatecontrol.backend.support.*;
import org.junit.jupiter.api.Test;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ChamadoAceiteClienteV08Test {
  private static Chamado corretivoPendente(){
    Chamado t=new Chamado();t.setId("CH-1");t.setTipo("Corretiva");t.setStatus("Aguardando confirmação do cliente");t.setPredioId("PRD-1");t.setTitulo("Porta");
    return t;
  }
  private static Usuario usuario(String perfil,String clienteId){
    Usuario u=new Usuario();u.setId("USR-1");u.setPerfil(perfil);u.setClienteId(clienteId);return u;
  }
  @Test void clienteDoMesmoPredioPodeConfirmar(){
    ChamadoRepository chamados=mock(ChamadoRepository.class);PredioRepository predios=mock(PredioRepository.class);
    ScopeService scope=mock(ScopeService.class);AuditService audit=mock(AuditService.class);
    ChamadoService service=new ChamadoService(chamados,predios,mock(ElevadorRepository.class),mock(UsuarioRepository.class),scope,audit);
    Chamado t=corretivoPendente();Predio p=new Predio();p.setId("PRD-1");p.setClienteId("CLI-1");
    Usuario u=usuario("cliente","CLI-1");
    when(scope.current()).thenReturn(u);when(scope.cliente(u)).thenReturn(true);
    when(chamados.findById("CH-1")).thenReturn(Optional.of(t));when(predios.findById("PRD-1")).thenReturn(Optional.of(p));
    var dto=service.confirmarCliente("CH-1");
    assertEquals("Concluído",dto.status());assertNotNull(dto.confirmadoEm());
    assertEquals("USR-1",dto.confirmadoPorClienteId());
    verify(chamados).save(t);verify(audit).record("CONFIRMAR_CONCLUSAO_CLIENTE","Chamado","CH-1");
  }
  @Test void outroCondominioNaoPodeConfirmar(){
    ChamadoRepository chamados=mock(ChamadoRepository.class);PredioRepository predios=mock(PredioRepository.class);
    ScopeService scope=mock(ScopeService.class);AuditService audit=mock(AuditService.class);
    ChamadoService service=new ChamadoService(chamados,predios,mock(ElevadorRepository.class),mock(UsuarioRepository.class),scope,audit);
    Chamado t=corretivoPendente();Predio p=new Predio();p.setId("PRD-1");p.setClienteId("CLI-OUTRO");
    Usuario u=usuario("cliente","CLI-1");when(scope.current()).thenReturn(u);when(scope.cliente(u)).thenReturn(true);
    when(chamados.findById("CH-1")).thenReturn(Optional.of(t));when(predios.findById("PRD-1")).thenReturn(Optional.of(p));
    assertThrows(ApiException.class,()->service.confirmarCliente("CH-1"));
    verify(chamados,never()).save(any());
  }
  @Test void administradorNaoConfirmaAceiteDeCliente(){
    ScopeService scope=mock(ScopeService.class);
    Usuario u=usuario("admin",null);when(scope.current()).thenReturn(u);
    ChamadoService service=new ChamadoService(mock(ChamadoRepository.class),mock(PredioRepository.class),mock(ElevadorRepository.class),mock(UsuarioRepository.class),scope,mock(AuditService.class));
    assertThrows(ApiException.class,()->service.confirmarCliente("CH-1"));
  }
}
