package backend.academy.linktracker.bot.api.grpc;

import io.grpc.*;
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

        log.atError()
                .addKeyValue("grpcMethod", call.getMethodDescriptor().getFullMethodName())
                .addKeyValue("status", status.getCode())
                .setCause(ex)
                .log("gRPC request failed");

        call.close(status.withDescription(ex.getMessage()), new Metadata());
    }

    private Status mapStatus(Throwable ex) {
        if (ex instanceof IllegalArgumentException || ex instanceof ConstraintViolationException) {
            return Status.INVALID_ARGUMENT;
        }
        return Status.INTERNAL;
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
