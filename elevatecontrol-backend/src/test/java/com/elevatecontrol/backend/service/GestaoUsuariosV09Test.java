package com.elevatecontrol.backend.service;

import com.elevatecontrol.backend.domain.*;
import com.elevatecontrol.backend.repository.*;
import com.elevatecontrol.backend.security.ScopeService;
import com.elevatecontrol.backend.support.*;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GestaoUsuariosV09Test {
  private static Usuario admin(){
    Usuario u=new Usuario();u.setId("USR-1");u.setNome("Admin");u.setEmail("admin@example.com");
    u.setPerfil("admin");u.setAtivo(true);return u;
  }
  @Test void impedeDesativarProprioAdministrador(){
    UsuarioRepository users=mock(UsuarioRepository.class);
    ScopeService scope=mock(ScopeService.class);
    Usuario actor=admin();
    when(scope.current()).thenReturn(actor);
    when(users.findById("USR-1")).thenReturn(Optional.of(actor));
    UsuarioService service=new UsuarioService(users,mock(ClienteRepository.class),mock(ChamadoRepository.class),scope,mock(AuditService.class),mock(org.springframework.security.crypto.password.PasswordEncoder.class));
    assertThrows(ApiException.class,()->service.setActivity("USR-1",false));
    verify(users,never()).save(any());
  }
  @Test void permiteDesativarOutroAdminQuandoHaDoisAtivos(){
    UsuarioRepository users=mock(UsuarioRepository.class);
    ScopeService scope=mock(ScopeService.class);
    Usuario actor=admin();Usuario last=admin();last.setId("USR-2");
    when(scope.current()).thenReturn(actor);
    when(users.findById("USR-2")).thenReturn(Optional.of(last));
    when(users.findByPerfil("admin")).thenReturn(List.of(actor,last));
    UsuarioService service=new UsuarioService(users,mock(ClienteRepository.class),mock(ChamadoRepository.class),scope,mock(AuditService.class),mock(org.springframework.security.crypto.password.PasswordEncoder.class));
    // Com dois admins ativos, a operação é permitida.
    assertFalse(service.setActivity("USR-2",false).ativo());
    verify(users).save(last);
  }
}
