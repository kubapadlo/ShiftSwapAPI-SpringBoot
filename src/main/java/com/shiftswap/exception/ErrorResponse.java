package com.shiftswap.exception;

import java.time.LocalDateTime;

// Spójny kontrakt z frontendem: Niezależnie od tego, co się zepsuje, odpowiedź zawsze ma ten sam kształt (ErrorResponse). Frontend nie musi zgadywać, jak odczytać błąd
public record ErrorResponse(int status, String message, LocalDateTime timestamp) {
}
