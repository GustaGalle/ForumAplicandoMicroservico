package com.ifsp.forum.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ForumRequestDTO {
    private String nome;
    private String descricao;
    private Long usuarioId;
}
