package com.saludvital.integration;

import com.saludvital.integration.routes.PreRegistroRoute;
import org.apache.camel.main.Main;

public class MainApp {
    public static void main(String[] args) throws Exception {
        Main main = new Main();
        main.configure().addRoutesBuilder(new PreRegistroRoute());
        main.run(args);
    }
}
