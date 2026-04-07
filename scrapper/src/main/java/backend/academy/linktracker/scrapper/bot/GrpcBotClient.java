package backend.academy.linktracker.scrapper.bot;

import backend.academy.linktracker.grpc.BotGrpcServiceGrpc;
import backend.academy.linktracker.grpc.LinkUpdateGrpcRequest;
import backend.academy.linktracker.scrapper.bot.dto.LinkUpdate;
import io.grpc.ManagedChannel;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class GrpcBotClient implements BotClient {
    private final BotGrpcServiceGrpc.BotGrpcServiceBlockingStub stub;

    public GrpcBotClient(ManagedChannel channel) {
        log.info("Using gRPC bot client");
        this.stub = BotGrpcServiceGrpc.newBlockingStub(channel);
    }

    @Override
    public void sendUpdate(LinkUpdate update) {
        var request = LinkUpdateGrpcRequest.newBuilder()
                .setId(update.id())
                .setUrl(update.url().toString())
                .setDescription(update.description() == null ? "" : update.description())
                .addAllTgChatIds(update.tgChatIds())
                .build();

        stub.sendUpdate(request);
    }
}
