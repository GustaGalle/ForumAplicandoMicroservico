package com.ifsp.forum.client;

import com.ifsp.forum.dto.UsuarioIntegrationDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "monolito-client", url = "http://localhost:8080")
public interface UsuarioClient {

    @GetMapping("/usuario/{id}")
    UsuarioIntegrationDTO buscarUsuario(@PathVariable("id") Long id);
}