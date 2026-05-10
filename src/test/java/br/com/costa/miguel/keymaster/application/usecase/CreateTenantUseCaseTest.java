package br.com.costa.miguel.keymaster.application.usecase;

import br.com.costa.miguel.keymaster.application.dataprovider.TenantDataProvider;
import br.com.costa.miguel.keymaster.domain.TenantDomain;
import br.com.costa.miguel.keymaster.infrastructure.exception.AlreadyExistsException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CreateTenantUseCaseTest {

    @Mock
    private TenantDataProvider tenantDataProvider;

    @InjectMocks
    private CreateTenantUseCase createTenantUseCase;

    private TenantDomain buildRequest() {
        return TenantDomain.builder()
                .name("acervo")
                .clientId("acervo-client")
                .build();
    }

    @Test
    @DisplayName("execute — deve criar tenant quando name e clientId são únicos")
    void deveCriarTenantQuandoDadosValidos() {
        // Arrange
        TenantDomain request = buildRequest();
        TenantDomain saved = TenantDomain.builder()
                .id(UUID.randomUUID())
                .name("acervo")
                .clientId("acervo-client")
                .active(true)
                .build();

        when(tenantDataProvider.findByName("acervo")).thenReturn(Optional.empty());
        when(tenantDataProvider.findByClientId("acervo-client")).thenReturn(Optional.empty());
        when(tenantDataProvider.save(request)).thenReturn(saved);

        // Act
        TenantDomain result = createTenantUseCase.execute(request);

        // Assert
        assertThat(result.getId()).isNotNull();
        assertThat(result.getActive()).isTrue();
        verify(tenantDataProvider).save(request);
    }

    @Test
    @DisplayName("execute — deve lançar AlreadyExistsException quando name já cadastrado")
    void deveLancarExcecaoQuandoNameJaExiste() {
        // Arrange
        TenantDomain request = buildRequest();
        when(tenantDataProvider.findByName("acervo"))
                .thenReturn(Optional.of(TenantDomain.builder().build()));

        // Act & Assert
        assertThatThrownBy(() -> createTenantUseCase.execute(request))
                .isInstanceOf(AlreadyExistsException.class)
                .hasMessageContaining("acervo");

        verify(tenantDataProvider, never()).save(any());
    }

    @Test
    @DisplayName("execute — deve lançar AlreadyExistsException quando clientId já cadastrado")
    void deveLancarExcecaoQuandoClientIdJaExiste() {
        // Arrange
        TenantDomain request = buildRequest();
        when(tenantDataProvider.findByName("acervo")).thenReturn(Optional.empty());
        when(tenantDataProvider.findByClientId("acervo-client"))
                .thenReturn(Optional.of(TenantDomain.builder().build()));

        // Act & Assert
        assertThatThrownBy(() -> createTenantUseCase.execute(request))
                .isInstanceOf(AlreadyExistsException.class)
                .hasMessageContaining("acervo-client");

        verify(tenantDataProvider, never()).save(any());
    }

    @Test
    @DisplayName("execute — deve definir active=true ao criar")
    void deveDefinirActiveTrueAoCriar() {
        // Arrange
        TenantDomain request = buildRequest();
        TenantDomain saved = buildRequest().toBuilder().id(UUID.randomUUID()).active(true).build();

        when(tenantDataProvider.findByName(any())).thenReturn(Optional.empty());
        when(tenantDataProvider.findByClientId(any())).thenReturn(Optional.empty());
        when(tenantDataProvider.save(any())).thenReturn(saved);

        // Act
        TenantDomain result = createTenantUseCase.execute(request);

        // Assert
        assertThat(result.getActive()).isTrue();
    }
}
