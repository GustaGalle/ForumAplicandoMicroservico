package com.ifsp.forum.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class UsuarioIntegrationDTO {
    private Long id;
    private String nome;
    private String email;
    private String tipo;
}