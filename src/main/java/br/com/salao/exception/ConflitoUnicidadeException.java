package br.com.salao.exception;

public class ConflitoUnicidadeException extends RuntimeException {
    public ConflitoUnicidadeException(String message) {
        super(message);
    }
}