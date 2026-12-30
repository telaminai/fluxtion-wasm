/* Copyright 2026 Gregory Higgins / Telamin. SPDX-License-Identifier: Apache-2.0 */
package com.acme.hello;

import org.teavm.classlib.ReflectionContext;
import org.teavm.classlib.ReflectionSupplier;
import org.teavm.model.MethodDescriptor;
import java.util.Collection;
import java.util.List;

/** TeaVM must retain service-registration methods for reflective injection; the SPI entry registers this supplier. */
public class ServiceReflection implements ReflectionSupplier {
    @Override
    public Collection<MethodDescriptor> getAccessibleMethods(ReflectionContext context, String className) {
        return switch (className) {
            case "com.acme.hello.TradeSummary" -> List.of(
                new MethodDescriptor("service", LabelService.class, void.class));
            case "com.telamin.fluxtion.runtime.output.SinkPublisher" -> List.of(
                new MethodDescriptor("messageSinkRegistered",
                    com.telamin.fluxtion.runtime.output.MessageSink.class, String.class, void.class),
                new MethodDescriptor("messageSinkDeregistered",
                    com.telamin.fluxtion.runtime.output.MessageSink.class, String.class, void.class));
            case "com.telamin.fluxtion.runtime.input.SubscriptionManagerNode" -> List.of(
                new MethodDescriptor("registerEventFeedService",
                    com.telamin.fluxtion.runtime.input.NamedFeed.class, String.class, void.class),
                new MethodDescriptor("deRegisterEventFeedService",
                    com.telamin.fluxtion.runtime.input.NamedFeed.class, String.class, void.class));
            default -> List.of();
        };
    }
}
