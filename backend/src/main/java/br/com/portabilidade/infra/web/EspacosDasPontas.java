package br.com.portabilidade.infra.web;

import java.beans.PropertyEditorSupport;
import org.apache.commons.lang3.StringUtils;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.InitBinder;

/**
 * Remove os espaços das pontas dos textos recebidos, como pede o contrato para cada {@link Identificador}. Nos da URL,
 * em qualquer controller, é automático; os do corpo JSON devem chamar {@link #remover}.
 */
@ControllerAdvice
class EspacosDasPontas {

    /** Texto ausente continua nulo, para a validação recusá-lo. */
    static String remover(String texto) {
        return StringUtils.trim(texto);
    }

    @InitBinder
    void removerDosTextosDaUrl(WebDataBinder binder) {
        binder.registerCustomEditor(String.class, new EditorSemEspacosDasPontas());
    }

    private static class EditorSemEspacosDasPontas extends PropertyEditorSupport {

        @Override
        public void setAsText(String texto) {
            setValue(remover(texto));
        }
    }
}
