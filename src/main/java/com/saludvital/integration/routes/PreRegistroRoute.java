package com.saludvital.integration.routes;

import com.saludvital.integration.processors.CsvValidationProcessor;
import org.apache.camel.builder.RouteBuilder;

public class PreRegistroRoute extends RouteBuilder {

    @Override
    public void configure() {

        onException(Exception.class)
            .handled(true)
            .log("ERROR técnico procesando ${file:name}: ${exception.message}")
            .toD("file:data/error?fileName=${file:onlyname.noext}_${date:now:yyyy-MM-dd_HHmmss}_exception.${file:ext}");

        from("file:data/input?include=.*\\.csv&delete=true&readLock=changed")
            .routeId("pre-registros-file-transfer")
            .log("Archivo detectado en input: ${file:name}")
            .process(new CsvValidationProcessor())
            .choice()
                .when(header("csvValid").isEqualTo(true))
                    .to("direct:valid-file")
                .otherwise()
                    .to("direct:invalid-file")
            .end();

        from("direct:valid-file")
            .routeId("valid-file-processing")
            .log("Archivo válido: ${file:name}. Se enviará a output y archive.")
            .toD("file:data/output?fileName=${file:name}")
            .toD("file:data/archive?fileName=${file:onlyname.noext}_${date:now:yyyy-MM-dd_HHmmss}.${file:ext}")
            .log("Procesamiento correcto: ${file:name} fue enviado a output y archivado con timestamp. El original fue retirado de input.");

        from("direct:invalid-file")
            .routeId("invalid-file-processing")
            .log("Archivo inválido: ${file:name}. Motivo: ${header.validationErrors}")
            .toD("file:data/error?fileName=${file:onlyname.noext}_${date:now:yyyy-MM-dd_HHmmss}.${file:ext}")
            .log("Archivo inválido enviado a error. El original fue retirado de input.");
    }
}