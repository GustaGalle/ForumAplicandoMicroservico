package com.ifsp.forum.entidys;

import jakarta.persistence.*;
import lombok.*;
import com.ifsp.forum.entidys.TipoUsuario;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table(name = "usuario")
@Entity
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "nome")
    private String nome;

    @Column(unique = true)
    private String email;

    private String password;

    @Enumerated(EnumType.STRING)
    private TipoUsuario tipo; // novo campo
}
