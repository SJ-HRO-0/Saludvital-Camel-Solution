package com.saludvital.integration.processors;

import org.apache.camel.Exchange;
import org.apache.camel.Processor;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class CsvValidationProcessor implements Processor {

    private static final String EXPECTED_HEADER = "patient_id,full_name,appointment_date,insurance_code";
    private static final Set<String> VALID_INSURANCE_CODES = Set.of("IESS", "PRIVADO", "NINGUNO");
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE;

    @Override
    public void process(Exchange exchange) {
        String body = exchange.getIn().getBody(String.class);
        String fileName = exchange.getIn().getHeader(Exchange.FILE_NAME, String.class);

        List<String> errors = validateCsv(body);
        boolean valid = errors.isEmpty();

        exchange.getIn().setHeader("csvValid", valid);
        exchange.getIn().setHeader("validationErrors", String.join(" | ", errors));
        exchange.getIn().setHeader("validatedFileName", fileName);
    }

    private List<String> validateCsv(String content) {
        List<String> errors = new ArrayList<>();

        if (content == null || content.trim().isEmpty()) {
            errors.add("El archivo está vacío.");
            return errors;
        }

        String[] allLines = content.replace("\r\n", "\n").replace("\r", "\n").split("\n");
        List<String> lines = new ArrayList<>();
        for (String line : allLines) {
            if (!line.trim().isEmpty()) {
                lines.add(line.trim());
            }
        }

        if (lines.isEmpty()) {
            errors.add("El archivo no contiene líneas útiles.");
            return errors;
        }

        String header = lines.get(0).trim();
        if (!EXPECTED_HEADER.equals(header)) {
            errors.add("Encabezado inválido. Esperado: " + EXPECTED_HEADER);
        }

        if (lines.size() == 1) {
            errors.add("El archivo no contiene registros de pacientes.");
            return errors;
        }

        for (int i = 1; i < lines.size(); i++) {
            int lineNumber = i + 1;
            String line = lines.get(i);
            String[] fields = line.split(",", -1);

            if (fields.length != 4) {
                errors.add("Línea " + lineNumber + ": cantidad de columnas inválida.");
                continue;
            }

            String patientId = fields[0].trim();
            String fullName = fields[1].trim();
            String appointmentDate = fields[2].trim();
            String insuranceCode = fields[3].trim().toUpperCase();

            if (patientId.isEmpty() || fullName.isEmpty() || appointmentDate.isEmpty() || insuranceCode.isEmpty()) {
                errors.add("Línea " + lineNumber + ": existen campos vacíos.");
            }

            if (!isValidDate(appointmentDate)) {
                errors.add("Línea " + lineNumber + ": appointment_date debe tener formato válido YYYY-MM-DD.");
            }

            if (!VALID_INSURANCE_CODES.contains(insuranceCode)) {
                errors.add("Línea " + lineNumber + ": insurance_code inválido. Valores permitidos: IESS, PRIVADO, NINGUNO.");
            }
        }

        return errors;
    }

    private boolean isValidDate(String value) {
        try {
            LocalDate.parse(value, DATE_FORMAT);
            return true;
        } catch (DateTimeParseException ex) {
            return false;
        }
    }
}
