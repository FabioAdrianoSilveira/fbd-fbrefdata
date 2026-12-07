package fbd_api.controller;

import java.time.Instant;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import fbd_api.dto.ErroApiResponseDTO;
import fbd_api.dto.CampoErroDTO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErroApiResponseDTO> handleIllegalArgument(
            IllegalArgumentException ex,
            HttpServletRequest request) {
        String mensagem = ex.getMessage() != null ? ex.getMessage() : "Parâmetro ou recurso inválido.";
        HttpStatus status = mensagem.toLowerCase().contains("não encontrado")
                || mensagem.toLowerCase().contains("nao encontrado")
                        ? HttpStatus.NOT_FOUND
                        : HttpStatus.BAD_REQUEST;

        log.warn("Erro de regra/recurso ({}): {}", status.value(), mensagem);
        return construirResposta(status, mensagem, request.getRequestURI(), null);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErroApiResponseDTO> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex,
            HttpServletRequest request) {
        List<CampoErroDTO> campos = ex.getBindingResult().getFieldErrors().stream()
                .map(erro -> new CampoErroDTO(erro.getField(), erro.getDefaultMessage()))
                .toList();

        log.warn("Falha de validação no corpo da requisição em {}: {} erro(s).", request.getRequestURI(),
                campos.size());
        return construirResposta(
                HttpStatus.BAD_REQUEST,
                "Erro de validação nos campos da requisição.",
                request.getRequestURI(),
                campos);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErroApiResponseDTO> handleConstraintViolation(
            ConstraintViolationException ex,
            HttpServletRequest request) {
        List<CampoErroDTO> campos = ex.getConstraintViolations().stream()
                .map(violacao -> new CampoErroDTO(violacao.getPropertyPath().toString(), violacao.getMessage()))
                .toList();

        log.warn("Violação de restrição em {}: {} erro(s).", request.getRequestURI(), campos.size());
        return construirResposta(
                HttpStatus.BAD_REQUEST,
                "Violação de restrição nos parâmetros da requisição.",
                request.getRequestURI(),
                campos);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErroApiResponseDTO> handleTypeMismatch(
            MethodArgumentTypeMismatchException ex,
            HttpServletRequest request) {
        String mensagem = String.format(
                "Valor inválido '%s' para o parâmetro '%s'.",
                ex.getValue(),
                ex.getName());
        log.warn("Erro de conversão de parâmetro em {}: {}", request.getRequestURI(), mensagem);
        return construirResposta(HttpStatus.BAD_REQUEST, mensagem, request.getRequestURI(), null);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErroApiResponseDTO> handleNotReadable(
            HttpMessageNotReadableException ex,
            HttpServletRequest request) {
        log.warn("Corpo da requisição ilegível ou JSON malformado em {}.", request.getRequestURI());
        return construirResposta(
                HttpStatus.BAD_REQUEST,
                "Corpo da requisição inválido ou JSON malformado.",
                request.getRequestURI(),
                null);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErroApiResponseDTO> handleGenericException(
            Exception ex,
            HttpServletRequest request) {
        log.error("Erro interno inesperado em {}.", request.getRequestURI(), ex);
        return construirResposta(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Ocorreu um erro interno inesperado.",
                request.getRequestURI(),
                null);
    }

    private ResponseEntity<ErroApiResponseDTO> construirResposta(
            HttpStatus status,
            String mensagem,
            String caminho,
            List<CampoErroDTO> campos) {
        ErroApiResponseDTO corpo = new ErroApiResponseDTO(
                Instant.now(),
                status.value(),
                status.getReasonPhrase(),
                mensagem,
                caminho,
                (campos == null || campos.isEmpty()) ? null : campos);
        return ResponseEntity.status(status).body(corpo);
    }
}