package br.com.centralsimulada.config;

import java.security.SecureRandom;
import java.util.HexFormat;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.test.context.support.TestPropertySourceUtils;

/** Fornece uma chave fictícia e aleatória aos testes, para nenhuma chave precisar ser gravada. */
public class ChaveDeTeste implements ApplicationContextInitializer<ConfigurableApplicationContext> {

    private static final String CHAVE_DO_CONTEXTO = aleatoria(64);

    @Override
    public void initialize(ConfigurableApplicationContext contexto) {
        TestPropertySourceUtils.addInlinedPropertiesToEnvironment(
                contexto, "CENTRAL_HMAC_SECRET=" + CHAVE_DO_CONTEXTO);
    }

    public static String aleatoria(int tamanho) {
        byte[] bytes = new byte[tamanho];
        new SecureRandom().nextBytes(bytes);
        return HexFormat.of().formatHex(bytes).substring(0, tamanho);
    }
}
