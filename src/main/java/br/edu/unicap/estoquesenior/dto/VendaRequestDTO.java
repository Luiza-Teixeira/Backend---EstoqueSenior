package br.edu.unicap.estoquesenior.dto;

import br.edu.unicap.estoquesenior.model.FormaPagamento;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record VendaRequestDTO(

        String clienteNome,

        @NotNull
        FormaPagamento formaPagamento,

        @NotEmpty
        List<@NotNull @Valid ItemVendaRequestDTO> itens

) {
}