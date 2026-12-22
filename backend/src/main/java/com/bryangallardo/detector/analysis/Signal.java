package com.bryangallardo.detector.analysis;

/**
 * Una sospecha detectada sobre un dominio. Tiene la misma forma que las señales
 * de la extensión, para que el popup pueda sumarlas sin transformarlas.
 */
public record Signal(String id, int weight, String message) {
}
