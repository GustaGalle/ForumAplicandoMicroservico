package com.ifsp.forum.dto;

import lombok.AllArgsConstructor;
import lombok.Builder; // <--- Essa é a importação que faz a mágica
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ComentarioResponseDTO {
    private Long id;
    private String mensagem;

    // Adaptado para microsserviços
    private Long postId;
    private Long usuarioId;


}