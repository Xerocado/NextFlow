package com.nextflow.lancamento;

import java.util.List;
import java.util.UUID;
import com.nextflow.autenticacao.UsuarioAutenticado;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/estabelecimentos/{empresaId}/lancamentos-rapidos")
public class LancamentoRapidoController {
    private final LancamentoRapidoService service;

    public LancamentoRapidoController(LancamentoRapidoService service) { this.service = service; }

    @PostMapping("/previa")
    public List<ItemLido> previa(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID empresaId,
            @Valid @RequestBody LoteEntrada entrada) {
        return service.previa(usuario.getId(), empresaId, entrada);
    }

    @PostMapping
    public LancamentoRapidoService.Resultado confirmar(@AuthenticationPrincipal UsuarioAutenticado usuario,
            @PathVariable UUID empresaId, @Valid @RequestBody LoteEntrada entrada,
            @RequestHeader(value = "Idempotency-Key", required = false) UUID chave) {
        return service.confirmar(usuario.getId(), empresaId, entrada, chave);
    }
}
