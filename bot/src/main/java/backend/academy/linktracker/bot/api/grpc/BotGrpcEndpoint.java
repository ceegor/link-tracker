package backend.academy.linktracker.bot.api.grpc;

import backend.academy.linktracker.bot.api.LinkUpdateNotifier;
import backend.academy.linktracker.bot.api.dto.LinkUpdate;
import backend.academy.linktracker.grpc.BotGrpcServiceGrpc;
import backend.academy.linktracker.grpc.LinkUpdateGrpcRequest;
import com.google.protobuf.Empty;
import io.grpc.stub.StreamObserver;
import java.net.URI;
import org.springframework.grpc.server.service.GrpcService;

@GrpcService
public class BotGrpcEndpoint extends BotGrpcServiceGrpc.BotGrpcServiceImplBase {

    private final LinkUpdateNotifier notifier;

    public BotGrpcEndpoint(LinkUpdateNotifier notifier) {
        this.notifier = notifier;
    }

    @Override
    public void sendUpdate(LinkUpdateGrpcRequest request, StreamObserver<Empty> responseObserver) {
        LinkUpdate update = new LinkUpdate(
                request.getId(), URI.create(request.getUrl()), request.getDescription(), request.getTgChatIdsList());

        notifier.notify(update);

        responseObserver.onNext(Empty.getDefaultInstance());
        responseObserver.onCompleted();
    }
}
