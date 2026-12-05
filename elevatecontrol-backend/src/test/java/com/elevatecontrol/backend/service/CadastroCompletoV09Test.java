package com.elevatecontrol.backend.service;

import com.elevatecontrol.backend.api.ApiModels.*;
import com.elevatecontrol.backend.domain.*;
import com.elevatecontrol.backend.repository.*;
import com.elevatecontrol.backend.security.ScopeService;
import com.elevatecontrol.backend.support.*;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CadastroCompletoV09Test {
  @Test void criaClientePredioEElevadoresNaMesmaOperacao(){
    ClienteRepository clients=mock(ClienteRepository.class);
    PredioRepository buildings=mock(PredioRepository.class);
    ElevadorRepository elevators=mock(ElevadorRepository.class);
    ScopeService scope=mock(ScopeService.class);
    AuditService audit=mock(AuditService.class);
    when(clients.findAll()).thenReturn(List.of());
    ClienteService service=new ClienteService(clients,buildings,elevators,scope,audit);
    var input=new CriarClienteCompleto(
      new CriarCliente("Condomínio Sol","CNPJ-1","Maria","maria@example.com","21900000000"),
      new DadosPredio("Edifício A","Rua 1, 100","Maria"),
      List.of(new DadosElevador("Social 01","Atlas","A"),new DadosElevador("Serviço 02","Otis","B")));
    var created=service.createComplete(input);
    assertEquals("Condomínio Sol",created.cliente().nome());
    assertEquals(created.cliente().id(),created.predio().clienteId());
    assertEquals(2,created.elevadores().size());
    assertTrue(created.elevadores().stream().allMatch(e->e.predioId().equals(created.predio().id())));
    verify(clients).save(any(Cliente.class));verify(buildings).save(any(Predio.class));
    verify(elevators,times(2)).save(any(Elevador.class));
  }
  @Test void naoAceitaIdentificacoesDuplicadas(){
    ClienteRepository clients=mock(ClienteRepository.class);
    ElevadorRepository elevators=mock(ElevadorRepository.class);
    ClienteService service=new ClienteService(clients,mock(PredioRepository.class),elevators,mock(ScopeService.class),mock(AuditService.class));
    var req=new CriarClienteCompleto(
      new CriarCliente("Condomínio","CNPJ","João","j@example.com","21900000000"),
      new DadosPredio("Prédio","Rua 1","Síndico"),
      List.of(new DadosElevador("Social","Atlas","X"),new DadosElevador("social","Atlas","Y")));
    assertThrows(ApiException.class,()->service.createComplete(req));
    verifyNoInteractions(clients,elevators);
  }
  @Test void desativacaoPreservaRegistroDoCliente(){
    ClienteRepository clients=mock(ClienteRepository.class);
    ClienteService service=new ClienteService(clients,mock(PredioRepository.class),mock(ElevadorRepository.class),mock(ScopeService.class),mock(AuditService.class));
    Cliente cliente=new Cliente();cliente.setId("CLI-1");cliente.setAtivo(true);
    when(clients.findById("CLI-1")).thenReturn(Optional.of(cliente));
    service.deactivate("CLI-1");
    assertFalse(cliente.getAtivo());verify(clients).save(cliente);
    verify(clients,never()).delete(any());
  }
}
