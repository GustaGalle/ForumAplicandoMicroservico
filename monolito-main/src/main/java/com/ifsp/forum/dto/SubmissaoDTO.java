package com.ifsp.forum.dto;

import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SubmissaoDTO {
    private Long usuarioId;
    private Long algoritmoId;
    private String codigo;
}
