package com.rafael.taskmanager.messaging;

import com.rafael.taskmanager.dto.TaskDTO.NotificacaoMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Component;

@Configuration
class RabbitMQConfig {

    @Value("${app.rabbitmq.exchange}") private String exchange;
    @Value("${app.rabbitmq.queue.tarefas}") private String queue;
    @Value("${app.rabbitmq.routing-key.atribuicao}") private String rkAtribuicao;

    @Bean public TopicExchange taskExchange() { return new TopicExchange(exchange); }
    @Bean public Queue tarefaAtribuidaQueue() { return QueueBuilder.durable(queue).build(); }
    @Bean public Binding binding(Queue tarefaAtribuidaQueue, TopicExchange taskExchange) {
        return BindingBuilder.bind(tarefaAtribuidaQueue).to(taskExchange).with(rkAtribuicao);
    }
    @Bean public Jackson2JsonMessageConverter messageConverter() { return new Jackson2JsonMessageConverter(); }
    @Bean public RabbitTemplate rabbitTemplate(ConnectionFactory cf) {
        RabbitTemplate t = new RabbitTemplate(cf);
        t.setMessageConverter(messageConverter());
        return t;
    }
}

@Component
@RequiredArgsConstructor
@Slf4j
public class NotificacaoProducer {

    private final RabbitTemplate rabbitTemplate;
    @Value("${app.rabbitmq.exchange}") private String exchange;
    @Value("${app.rabbitmq.routing-key.atribuicao}") private String rkAtribuicao;

    public void notificarAtribuicao(NotificacaoMessage msg) {
        rabbitTemplate.convertAndSend(exchange, rkAtribuicao, msg);
        log.info("Notificação enviada: tarefa={}, responsavel={}", msg.getTarefaId(), msg.getEmailResponsavel());
    }
}

@Component
@Slf4j
class NotificacaoConsumer {

    @RabbitListener(queues = "${app.rabbitmq.queue.tarefas}")
    public void processar(NotificacaoMessage msg) {
        log.info("============================================");
        log.info("📋 NOVA TAREFA ATRIBUÍDA");
        log.info("Para: {} <{}>", msg.getNomeResponsavel(), msg.getEmailResponsavel());
        log.info("Tarefa: #{} — {}", msg.getTarefaId(), msg.getTitulo());
        log.info("Gestor: {} <{}>", msg.getNomeGestor(), msg.getEmailGestor());
        log.info("Tipo: {}", msg.getTipo());
        log.info("============================================");

        // Aqui entraria integração real com:
        // - SendGrid / JavaMail para email
        // - Firebase para push notification
        // - Slack Webhook para notificação no canal do time
        simularEnvioEmail(msg);
    }

    private void simularEnvioEmail(NotificacaoMessage msg) {
        log.info("✉️  Simulando email para: {}", msg.getEmailResponsavel());
        log.info("Assunto: Você recebeu uma nova tarefa: {}", msg.getTitulo());
        log.info("Mensagem: {}", msg.getMensagem());
    }
}
