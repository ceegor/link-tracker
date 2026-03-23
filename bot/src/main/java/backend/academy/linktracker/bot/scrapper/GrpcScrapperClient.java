package backend.academy.linktracker.bot.scrapper;

import backend.academy.linktracker.bot.scrapper.dto.*;
import backend.academy.linktracker.bot.util.Lists;
import backend.academy.linktracker.grpc.*;
import io.grpc.ManagedChannel;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import java.net.URI;
import java.util.List;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class GrpcScrapperClient implements ScrapperClient {
    private final ScrapperGrpcServiceGrpc.ScrapperGrpcServiceBlockingStub stub;

    public GrpcScrapperClient(ManagedChannel channel) {
        log.info("Using gRPC scrapper client");
        this.stub = ScrapperGrpcServiceGrpc.newBlockingStub(channel);
    }

    @Override
    public void registerChat(long chatId) {
        try {
            stub.registerChat(ChatIdRequest.newBuilder().setChatId(chatId).build());
        } catch (StatusRuntimeException e) {
            throw toScrapperClientException(e);
        }
    }

    @Override
    public ListLinksResponse getLinks(long chatId) {
        try {
            ListLinksGrpcResponse response =
                    stub.getLinks(ChatIdRequest.newBuilder().setChatId(chatId).build());

            return new ListLinksResponse(
                    response.getLinksList().stream().map(this::toDto).toList(), response.getSize());
        } catch (StatusRuntimeException e) {
            throw toScrapperClientException(e);
        }
    }

    @Override
    public LinkResponse addLink(long chatId, AddLinkRequest request) {
        try {
            AddLinkGrpcRequest grpcRequest = AddLinkGrpcRequest.newBuilder()
                    .setChatId(chatId)
                    .setLink(request.link().toString())
                    .addAllTags(Lists.copyOrEmpty(request.tags()))
                    .addAllFilters(Lists.copyOrEmpty(request.filters()))
                    .build();

            return toDto(stub.addLink(grpcRequest));
        } catch (StatusRuntimeException e) {
            throw toScrapperClientException(e);
        }
    }

    @Override
    public LinkResponse removeLink(long chatId, RemoveLinkRequest request) {
        try {
            RemoveLinkGrpcRequest grpcRequest = RemoveLinkGrpcRequest.newBuilder()
                    .setChatId(chatId)
                    .setLink(request.link().toString())
                    .build();

            return toDto(stub.removeLink(grpcRequest));
        } catch (StatusRuntimeException e) {
            throw toScrapperClientException(e);
        }
    }

    private LinkResponse toDto(LinkGrpcResponse response) {
        return new LinkResponse(
                response.getId(), URI.create(response.getUrl()), response.getTagsList(), response.getFiltersList());
    }

    private ScrapperClientException toScrapperClientException(StatusRuntimeException e) {
        int statusCode = mapGrpcCodeToHttp(e.getStatus().getCode());
        String message = e.getStatus().getDescription();
        if (message == null || message.isBlank()) {
            message = "gRPC call to scrapper failed";
        }
        ApiErrorResponse response = new ApiErrorResponse(
                "gRPC error", String.valueOf(statusCode), e.getClass().getName(), message, List.of());
        return new ScrapperClientException(statusCode, response, e);
    }

    private int mapGrpcCodeToHttp(Status.Code code) {
        return switch (code) {
            case INVALID_ARGUMENT -> 400;
            case NOT_FOUND -> 404;
            case ALREADY_EXISTS -> 409;
            case PERMISSION_DENIED -> 403;
            case UNAUTHENTICATED -> 401;
            case UNAVAILABLE -> 503;
            default -> 500;
        };
    }
}
