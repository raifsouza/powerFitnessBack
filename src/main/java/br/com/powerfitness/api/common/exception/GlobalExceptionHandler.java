package br.com.powerfitness.api.common.exception;

import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import jakarta.servlet.http.HttpServletRequest;

@RestControllerAdvice
public class GlobalExceptionHandler {

        private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

        @ExceptionHandler(MethodArgumentNotValidException.class)
        public ResponseEntity<ApiErrorResponse> handleValidation(
                        MethodArgumentNotValidException ex,
                        HttpServletRequest request) {
                Map<String, String> campos = new LinkedHashMap<>();
                for (FieldError fe : ex.getBindingResult().getFieldErrors()) {
                        campos.putIfAbsent(fe.getField(), fe.getDefaultMessage());
                }

                ApiErrorResponse body = new ApiErrorResponse(
                                OffsetDateTime.now(),
                                HttpStatus.BAD_REQUEST.value(),
                                "Erro de validação",
                                "Um ou mais campos estão inválidos",
                                request.getRequestURI(),
                                campos);
                return ResponseEntity.badRequest().body(body);
        }

        @ExceptionHandler(ResponseStatusException.class)
        public ResponseEntity<ApiErrorResponse> handleResponseStatus(
                        ResponseStatusException ex,
                        HttpServletRequest request) {
                HttpStatus status = HttpStatus.valueOf(ex.getStatusCode().value());
                ApiErrorResponse body = new ApiErrorResponse(
                                OffsetDateTime.now(),
                                status.value(),
                                status.getReasonPhrase(),
                                ex.getReason() != null ? ex.getReason() : "Erro na requisição",
                                request.getRequestURI(),
                                Map.of());
                return ResponseEntity.status(status).body(body);
        }

        @ExceptionHandler(AccessDeniedException.class)
        public ResponseEntity<ApiErrorResponse> handleAccessDenied(
                        AccessDeniedException ex,
                        HttpServletRequest request) {
                ApiErrorResponse body = new ApiErrorResponse(
                                OffsetDateTime.now(),
                                HttpStatus.FORBIDDEN.value(),
                                "Acesso negado",
                                "Você não tem permissão para executar esta operação",
                                request.getRequestURI(),
                                Map.of());
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(body);
        }

        @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
        public ResponseEntity<ApiErrorResponse> handleMethodNotSupported(
                        HttpRequestMethodNotSupportedException ex,
                        HttpServletRequest request) {
                ApiErrorResponse body = new ApiErrorResponse(
                                OffsetDateTime.now(),
                                HttpStatus.METHOD_NOT_ALLOWED.value(),
                                "Método não permitido",
                                ex.getMessage() != null ? ex.getMessage() : "Método HTTP não suportado para esta rota",
                                request.getRequestURI(),
                                Map.of());
                return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED).body(body);
        }

        @ExceptionHandler(DataIntegrityViolationException.class)
        public ResponseEntity<ApiErrorResponse> handleDataIntegrity(
                        DataIntegrityViolationException ex,
                        HttpServletRequest request) {
                log.warn("Violação de integridade na rota {}: {}", request.getRequestURI(),
                                ex.getMostSpecificCause().getMessage());
                ApiErrorResponse body = new ApiErrorResponse(
                                OffsetDateTime.now(),
                                HttpStatus.CONFLICT.value(),
                                "Conflito de dados",
                                "Não foi possível concluir a operação devido a restrição de integridade dos dados",
                                request.getRequestURI(),
                                Map.of());
                return ResponseEntity.status(HttpStatus.CONFLICT).body(body);
        }

        @ExceptionHandler(Exception.class)
        public ResponseEntity<ApiErrorResponse> handleGeneric(
                        Exception ex,
                        HttpServletRequest request) {
                log.error("Erro interno inesperado na rota {}", request.getRequestURI(), ex);
                ApiErrorResponse body = new ApiErrorResponse(
                                OffsetDateTime.now(),
                                HttpStatus.INTERNAL_SERVER_ERROR.value(),
                                "Erro interno do servidor",
                                "Ocorreu um erro inesperado. Tente novamente mais tarde.",
                                request.getRequestURI(),
                                Map.of());
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(body);
        }
}