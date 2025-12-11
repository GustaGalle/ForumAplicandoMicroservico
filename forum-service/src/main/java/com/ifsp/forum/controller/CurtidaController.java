package com.ifsp.forum.controller;

import com.ifsp.forum.business.CurtidaService;
import com.ifsp.forum.dto.CurtidaRequestDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/curtida")
@RequiredArgsConstructor
public class CurtidaController {

    private final CurtidaService curtidaService;

    @PostMapping("/salvar")
    public ResponseEntity<Void> salvarCurtida(@RequestBody CurtidaRequestDTO dto) {
        curtidaService.curtir(dto);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/deletar/{id}")
    public ResponseEntity<Void> removerCurtida(@PathVariable Long id) {
        curtidaService.removerCurtida(id);
        return ResponseEntity.noContent().build();
    }
}