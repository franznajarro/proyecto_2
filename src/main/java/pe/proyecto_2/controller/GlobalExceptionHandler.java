package pe.proyecto_2.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/** Evita mostrar trazas al usuario y deja el error registrado en el log. */
@ControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /** Dato mal formado enviado por el cliente (por ejemplo /ventas/abc): es un 400, no un fallo del servidor. */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public String solicitudInvalida(MethodArgumentTypeMismatchException e, Model model) {
        log.warn("Solicitud con parámetro inválido: {}", e.getName());
        model.addAttribute("mensaje", "La solicitud no es válida.");
        return "error";
    }

    @ExceptionHandler(RuntimeException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public String manejar(RuntimeException e, Model model) {
        log.error("Error no controlado", e);
        model.addAttribute("mensaje", "Ocurrió un error inesperado. Intente nuevamente.");
        return "error";
    }
}
