package dev.streamflix.reviews;

import dev.streamflix.ratings.grpc.RatingServiceGrpc;
import dev.streamflix.ratings.grpc.RatingServiceGrpc.RatingServiceBlockingStub;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.grpc.client.GrpcChannelFactory;

@Configuration(proxyBeanMethods = false)
public class GrpcClientConfig {

    /** O nome "ratings" aponta para spring.grpc.client.channel.ratings no application.yaml. */
    @Bean
    RatingServiceBlockingStub ratingStub(GrpcChannelFactory channels) {
        var channel = channels.createChannel("ratings");
        // Inicia a conexão já na subida: a primeira requisição não paga o custo do handshake
        // dentro do deadline curto de 300 ms.
        channel.getState(true);
        return RatingServiceGrpc.newBlockingStub(channel);
    }
}
