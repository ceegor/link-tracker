package backend.academy.linktracker.scrapper.api.grpc;

import backend.academy.linktracker.grpc.AddLinkGrpcRequest;
import backend.academy.linktracker.grpc.ChatIdRequest;
import backend.academy.linktracker.grpc.LinkGrpcResponse;
import backend.academy.linktracker.grpc.ListLinksGrpcResponse;
import backend.academy.linktracker.grpc.RemoveLinkGrpcRequest;
import backend.academy.linktracker.grpc.ScrapperGrpcServiceGrpc;
import backend.academy.linktracker.scrapper.api.dto.AddLinkRequest;
import backend.academy.linktracker.scrapper.api.dto.LinkResponse;
import backend.academy.linktracker.scrapper.api.dto.RemoveLinkRequest;
import backend.academy.linktracker.scrapper.domain.exception.ChatAlreadyExistsException;
import backend.academy.linktracker.scrapper.domain.exception.LinkAlreadyTrackedException;
import backend.academy.linktracker.scrapper.domain.exception.LinkNotFoundException;
import backend.academy.linktracker.scrapper.domain.service.ScrapperService;
import com.google.protobuf.Empty;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import java.net.URI;
import org.springframework.grpc.server.service.GrpcService;

@GrpcService
public class ScrapperGrpcEndpoint extends ScrapperGrpcServiceGrpc.ScrapperGrpcServiceImplBase {

    private final ScrapperService scrapperService;

    public ScrapperGrpcEndpoint(ScrapperService scrapperService) {
        this.scrapperService = scrapperService;
    }

    @Override
    public void registerChat(ChatIdRequest request, StreamObserver<Empty> responseObserver) {
        try {
            scrapperService.registerChat(request.getChatId());
            responseObserver.onNext(Empty.getDefaultInstance());
            responseObserver.onCompleted();
        } catch (ChatAlreadyExistsException e) {
            responseObserver.onNext(Empty.getDefaultInstance());
            responseObserver.onCompleted();
        } catch (Exception e) {
            responseObserver.onError(
                    Status.INTERNAL.withDescription(e.getMessage()).asRuntimeException());
        }
    }

    @Override
    public void deleteChat(ChatIdRequest request, StreamObserver<Empty> responseObserver) {
        scrapperService.deleteChat(request.getChatId());
        responseObserver.onNext(Empty.getDefaultInstance());
        responseObserver.onCompleted();
    }

    @Override
    public void getLinks(ChatIdRequest request, StreamObserver<ListLinksGrpcResponse> responseObserver) {
        var response = scrapperService.getLinks(request.getChatId());

        var grpcResponse = ListLinksGrpcResponse.newBuilder()
                .addAllLinks(response.links().stream().map(this::toGrpc).toList())
                .setSize(response.size())
                .build();

        responseObserver.onNext(grpcResponse);
        responseObserver.onCompleted();
    }

    @Override
    public void addLink(AddLinkGrpcRequest request, StreamObserver<LinkGrpcResponse> responseObserver) {
        try {
            LinkResponse response = scrapperService.addLink(
                    request.getChatId(),
                    new AddLinkRequest(URI.create(request.getLink()), request.getTagsList(), request.getFiltersList()));

            responseObserver.onNext(toGrpc(response));
            responseObserver.onCompleted();

        } catch (LinkAlreadyTrackedException e) {
            responseObserver.onError(
                    Status.ALREADY_EXISTS.withDescription(e.getMessage()).asRuntimeException());
        } catch (IllegalArgumentException e) {
            responseObserver.onError(
                    Status.INVALID_ARGUMENT.withDescription(e.getMessage()).asRuntimeException());
        } catch (Exception e) {
            responseObserver.onError(
                    Status.INTERNAL.withDescription(e.getMessage()).asRuntimeException());
        }
    }

    @Override
    public void removeLink(RemoveLinkGrpcRequest request, StreamObserver<LinkGrpcResponse> responseObserver) {
        try {
            LinkResponse response = scrapperService.removeLink(
                    request.getChatId(), new RemoveLinkRequest(URI.create(request.getLink())));

            responseObserver.onNext(toGrpc(response));
            responseObserver.onCompleted();

        } catch (LinkNotFoundException e) {
            responseObserver.onError(
                    Status.NOT_FOUND.withDescription(e.getMessage()).asRuntimeException());
        } catch (IllegalArgumentException e) {
            responseObserver.onError(
                    Status.INVALID_ARGUMENT.withDescription(e.getMessage()).asRuntimeException());
        } catch (Exception e) {
            responseObserver.onError(
                    Status.INTERNAL.withDescription(e.getMessage()).asRuntimeException());
        }
    }

    private LinkGrpcResponse toGrpc(LinkResponse response) {
        return LinkGrpcResponse.newBuilder()
                .setId(response.id())
                .setUrl(response.url().toString())
                .addAllTags(response.tags())
                .addAllFilters(response.filters())
                .build();
    }
}
