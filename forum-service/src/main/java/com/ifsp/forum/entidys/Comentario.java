package com.ifsp.forum.entidys; // Se mudou a pasta, ajuste o pacote (ex: com.ifsp.forum.entity)

import com.fasterxml.jackson.annotation.JsonBackReference;
import jakarta.persistence.*;
import lombok.*;

import java.util.List;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table(name = "comentario")
@Entity
public class Comentario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String mensagem;


    @Column(name = "usuario_id")
    private Long usuarioId;


    @ManyToOne
    @JoinColumn(name = "post_id")
    @JsonBackReference
    private Post post;

    @OneToMany(mappedBy = "comentario", cascade = CascadeType.ALL)
    private List<Curtida> curtidas;
}