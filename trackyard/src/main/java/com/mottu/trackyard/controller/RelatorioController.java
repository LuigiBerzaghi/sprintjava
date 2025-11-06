package com.mottu.trackyard.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.mottu.trackyard.service.RelatorioService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class RelatorioController {

    private final RelatorioService relatorioService;
    private final ObjectMapper objectMapper;

    public RelatorioController(RelatorioService relatorioService, ObjectMapper objectMapper) {
        this.relatorioService = relatorioService;
        this.objectMapper = objectMapper;
    }

    @GetMapping("/executar-relatorios")
    public ResponseEntity<ObjectNode> executarRelatorios() {
        var outputLines = relatorioService.executarRelatorios();

        ObjectNode response = objectMapper.createObjectNode();
        response.put("status", "sucesso");
        response.put("mensagem", "Procedures executadas com sucesso.");
        ArrayNode outputArray = objectMapper.createArrayNode();
        for (String line : outputLines) {
            outputArray.add(line);
        }
        response.set("saidaDbmsOutput", outputArray);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/moto-json/{id}")
    public ResponseEntity<ObjectNode> getMotoJson(@PathVariable("id") String idMoto) {
        String motoJson = relatorioService.getMotoJson(idMoto);

        ObjectNode response = objectMapper.createObjectNode();
        response.put("motoId", idMoto);

        if (motoJson == null || motoJson.isBlank()) {
            response.put("mensagem", "Nenhum dado encontrado para a moto informada.");
            return ResponseEntity.ok(response);
        }

        try {
            response.set("dados", objectMapper.readTree(motoJson));
        } catch (JsonProcessingException exception) {
            response.put("dados", motoJson);
            response.put("aviso", "Conteudo retornado nao e um JSON valido. Texto retornado no campo 'dados'.");
        }

        return ResponseEntity.ok(response);
    }

    @GetMapping("/validar-placa")
    public ResponseEntity<ObjectNode> validarPlaca(@RequestParam("placa") String placa,
                                                   @RequestParam("valor") double valor) {
        String resultado = relatorioService.validarPlacaValor(placa, valor);

        ObjectNode response = objectMapper.createObjectNode();
        response.put("placa", placa);
        response.put("valor", valor);
        response.put("mensagem", resultado != null ? resultado : "Sem mensagem retornada pelo banco.");

        return ResponseEntity.ok(response);
    }
}
