package backend.academy.linktracker.scrapper.bot;

import backend.academy.linktracker.grpc.BotGrpcServiceGrpc;
import backend.academy.linktracker.grpc.BotNotificationGrpcRequest;
import backend.academy.linktracker.grpc.NotificationTypeGrpc;
import backend.academy.linktracker.scrapper.bot.dto.BotNotification;
import backend.academy.linktracker.scrapper.bot.dto.NotificationType;
import io.grpc.ManagedChannel;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class GrpcNotificationPublisher implements NotificationPublisher {
    private final BotGrpcServiceGrpc.BotGrpcServiceBlockingStub stub;

    public GrpcNotificationPublisher(ManagedChannel channel) {
        log.info("Using gRPC notification publisher");
        this.stub = BotGrpcServiceGrpc.newBlockingStub(channel);
    }

    @Override
    public void publish(BotNotification notification) {
        var request = BotNotificationGrpcRequest.newBuilder()
                .setType(toGrpcType(notification.type()))
                .setText(notification.text())
                .addAllTgChatIds(notification.tgChatIds())
                .build();

        stub.sendNotification(request);
    }

    private static NotificationTypeGrpc toGrpcType(NotificationType type) {
        return switch (type) {
            case LINK_UPDATE -> NotificationTypeGrpc.LINK_UPDATE;
            case PROCESSING_FAILURE_REPORT -> NotificationTypeGrpc.PROCESSING_FAILURE_REPORT;
        };
    }
}
