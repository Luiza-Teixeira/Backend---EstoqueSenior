package br.edu.unicap.estoquesenior.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record VendaRequestDTO(
        @NotEmpty List<@NotNull @Valid ItemVendaRequestDTO> itens
) {}
