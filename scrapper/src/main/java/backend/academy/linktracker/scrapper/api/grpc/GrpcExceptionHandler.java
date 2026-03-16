package backend.academy.linktracker.scrapper.api.grpc;

import backend.academy.linktracker.scrapper.domain.exception.ChatAlreadyExistsException;
import backend.academy.linktracker.scrapper.domain.exception.ChatNotFoundException;
import backend.academy.linktracker.scrapper.domain.exception.LinkAlreadyTrackedException;
import backend.academy.linktracker.scrapper.domain.exception.LinkNotFoundException;
import io.grpc.ForwardingServerCallListener;
import io.grpc.Metadata;
import io.grpc.ServerCall;
import io.grpc.ServerCallHandler;
import io.grpc.ServerInterceptor;
import io.grpc.Status;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.grpc.server.GlobalServerInterceptor;

@Slf4j
@GlobalServerInterceptor
public class GrpcExceptionHandler implements ServerInterceptor {

    @Override
    public <ReqT, RespT> ServerCall.Listener<ReqT> interceptCall(
            ServerCall<ReqT, RespT> call, Metadata headers, ServerCallHandler<ReqT, RespT> next) {

        try {
            return new ExceptionHandlingListener<>(next.startCall(call, headers), call);
        } catch (Throwable ex) {
            close(call, ex);
            return new ServerCall.Listener<>() {};
        }
    }

    private <ReqT, RespT> void close(ServerCall<ReqT, RespT> call, Throwable ex) {
        Status status = mapStatus(ex);

        log.atWarn()
                .addKeyValue("grpcMethod", call.getMethodDescriptor().getFullMethodName())
                .addKeyValue("status", status.getCode())
                .setCause(ex)
                .log("gRPC request failed");

        call.close(status.withDescription(safeMessage(ex)), new Metadata());
    }

    private Status mapStatus(Throwable ex) {
        if (ex instanceof IllegalArgumentException || ex instanceof ConstraintViolationException) {
            return Status.INVALID_ARGUMENT;
        }

        if (ex instanceof ChatNotFoundException || ex instanceof LinkNotFoundException) {
            return Status.NOT_FOUND;
        }

        if (ex instanceof ChatAlreadyExistsException || ex instanceof LinkAlreadyTrackedException) {
            return Status.ALREADY_EXISTS;
        }

        return Status.INTERNAL;
    }

    private String safeMessage(Throwable ex) {
        return ex.getMessage() == null || ex.getMessage().isBlank() ? "Unexpected error" : ex.getMessage();
    }

    private final class ExceptionHandlingListener<ReqT, RespT>
            extends ForwardingServerCallListener.SimpleForwardingServerCallListener<ReqT> {

        private final ServerCall<ReqT, RespT> call;

        private ExceptionHandlingListener(ServerCall.Listener<ReqT> delegate, ServerCall<ReqT, RespT> call) {
            super(delegate);
            this.call = call;
        }

        @Override
        public void onMessage(ReqT message) {
            try {
                super.onMessage(message);
            } catch (Throwable ex) {
                close(call, ex);
            }
        }

        @Override
        public void onHalfClose() {
            try {
                super.onHalfClose();
            } catch (Throwable ex) {
                close(call, ex);
            }
        }

        @Override
        public void onReady() {
            try {
                super.onReady();
            } catch (Throwable ex) {
                close(call, ex);
            }
        }
    }
}
