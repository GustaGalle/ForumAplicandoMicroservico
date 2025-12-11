package com.ifsp.forum.controller;

import com.ifsp.forum.business.ComentarioService;
import com.ifsp.forum.dto.ComentarioRequestDTO;
import com.ifsp.forum.dto.ComentarioResponseDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/comentario")
@RequiredArgsConstructor
public class ComentarioController {

    private final ComentarioService comentarioService;

    @PostMapping("/salvar")
    public ResponseEntity<Void> salvarComentario(@RequestBody ComentarioRequestDTO dto) {
        comentarioService.salvarComentario(dto);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/post/{postId}")
    public ResponseEntity<List<ComentarioResponseDTO>> listarComentariosPorPost(@PathVariable Long postId) {
        return ResponseEntity.ok(comentarioService.listarComentariosPorPost(postId));
    }

    @PutMapping("/atualizar/{id}")
    public ResponseEntity<Void> atualizarComentario(@PathVariable Long id, @RequestBody ComentarioRequestDTO dto) {
        comentarioService.atualizarComentario(id, dto);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/deletar/{id}")
    public ResponseEntity<Void> deletarComentario(@PathVariable Long id) {
        comentarioService.deletarComentario(id);
        return ResponseEntity.noContent().build();
    }
}