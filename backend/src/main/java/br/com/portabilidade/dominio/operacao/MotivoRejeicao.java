package br.com.portabilidade.dominio.operacao;

import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

/** Motivo dado pela Central. É texto externo: guarda-se limpo e com tamanho limitado. */
public final class MotivoRejeicao {

    private static final int TAMANHO_MAXIMO = 300;
    private static final MotivoRejeicao NAO_INFORMADO = new MotivoRejeicao("");
    // Cc: controles comuns. Cf: caracteres invisíveis, como os que invertem a ordem de exibição do texto.
    private static final Pattern CARACTERES_DE_CONTROLE = Pattern.compile("[\\p{Cc}\\p{Cf}]");

    private final String texto;

    private MotivoRejeicao(String texto) {
        this.texto = texto;
    }

    public static MotivoRejeicao informado(String textoExterno) {
        String semControle = CARACTERES_DE_CONTROLE.matcher(textoExterno).replaceAll("");
        return new MotivoRejeicao(limitar(semControle.strip()));
    }

    public static MotivoRejeicao naoInformado() {
        return NAO_INFORMADO;
    }

    public Optional<String> texto() {
        return texto.isEmpty() ? Optional.empty() : Optional.of(texto);
    }

    private static String limitar(String texto) {
        if (texto.length() <= TAMANHO_MAXIMO) {
            return texto;
        }
        // Um emoji ocupa duas posições: cortado ao meio, viraria um caractere inválido.
        boolean corteParteCaractere = Character.isHighSurrogate(texto.charAt(TAMANHO_MAXIMO - 1));
        int fim = corteParteCaractere ? TAMANHO_MAXIMO - 1 : TAMANHO_MAXIMO;
        return texto.substring(0, fim);
    }

    @Override
    public boolean equals(Object outro) {
        return outro instanceof MotivoRejeicao motivo && texto.equals(motivo.texto);
    }

    @Override
    public int hashCode() {
        return Objects.hash(texto);
    }

    @Override
    public String toString() {
        return "MotivoRejeicao[" + texto + "]";
    }
}
