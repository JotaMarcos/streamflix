package dev.streamflix.advisor;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;

/** Dublê do tipo fake: responde a partir do texto do prompt, sem rede nem GPU. */
class FakeChatModel implements ChatModel {

    final List<String> prompts = new ArrayList<>();
    private final Function<String, String> responder;

    FakeChatModel(Function<String, String> responder) {
        this.responder = responder;
    }

    @Override
    public synchronized ChatResponse call(Prompt prompt) {
        String text = prompt.getContents();
        prompts.add(text);
        return new ChatResponse(List.of(new Generation(new AssistantMessage(responder.apply(text)))));
    }
}
