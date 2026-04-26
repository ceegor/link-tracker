package backend.academy.linktracker.bot.api.grpc;

import backend.academy.linktracker.bot.api.BotNotificationHandler;
import backend.academy.linktracker.bot.api.dto.BotNotification;
import backend.academy.linktracker.bot.api.dto.NotificationType;
import backend.academy.linktracker.grpc.BotGrpcServiceGrpc;
import backend.academy.linktracker.grpc.BotNotificationGrpcRequest;
import backend.academy.linktracker.grpc.NotificationTypeGrpc;
import com.google.protobuf.Empty;
import io.grpc.stub.StreamObserver;
import org.springframework.grpc.server.service.GrpcService;

@GrpcService
public class BotGrpcEndpoint extends BotGrpcServiceGrpc.BotGrpcServiceImplBase {

    private final BotNotificationHandler handler;

    public BotGrpcEndpoint(BotNotificationHandler handler) {
        this.handler = handler;
    }

    @Override
    public void sendNotification(BotNotificationGrpcRequest request, StreamObserver<Empty> responseObserver) {
        BotNotification notification =
                new BotNotification(fromGrpcType(request.getType()), request.getText(), request.getTgChatIdsList());

        handler.handle(notification);

        responseObserver.onNext(Empty.getDefaultInstance());
        responseObserver.onCompleted();
    }

    private static NotificationType fromGrpcType(NotificationTypeGrpc type) {
        return switch (type) {
            case LINK_UPDATE -> NotificationType.LINK_UPDATE;
            case PROCESSING_FAILURE_REPORT -> NotificationType.PROCESSING_FAILURE_REPORT;
            case UNRECOGNIZED -> throw new IllegalArgumentException("Unsupported grpc notification type: " + type);
        };
    }
}
