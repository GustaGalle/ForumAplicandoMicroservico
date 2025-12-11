package com.ifsp.forum.entidys;

import com.fasterxml.jackson.annotation.JsonManagedReference;
import jakarta.persistence.*;
import lombok.*;

import java.util.List;
// ⚠️ IMPORTANTE: Remova o import de Usuario aqui em cima!

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table(name = "forum")
@Entity
public class Forum {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String nome;
    private String descricao;

    @ElementCollection
    @CollectionTable(
            name = "forum_usuarios",
            joinColumns = @JoinColumn(name = "forum_id")
    )
    @Column(name = "usuario_id")
    private List<Long> usuariosIds;
    @OneToMany(mappedBy = "forum", cascade = CascadeType.ALL)
    @JsonManagedReference
    private List<Topico> topicos;
}