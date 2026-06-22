package com.redhat.poc.requestinterceptor;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class StartupLogger implements ApplicationRunner {

	private static final Logger log = LoggerFactory.getLogger(StartupLogger.class);

	@Override
	public void run(ApplicationArguments args) {
		log.info("""
				🚀============================================================
				👋 Olá, eu sou o request-interceptor!
				🧩 Sou uma aplicação Spring Boot criada para interceptar requisições
				🔐 através de um External Authorization do Istio/Envoy.

				✅ Neste modo de PoC, eu SEMPRE autorizo as requisições.
				🧠 Futuramente, alguma checagem poderia ser implementada em mim,
				   como validação de token, análise de headers, inspeção de payload,
				   regras de segurança ou integração com um sistema externo.

				📋 Por enquanto, eu apenas registro em log todos os requests que intercepto
				   e retorno HTTP 200 OK para que a requisição original continue
				   até o serviço de destino.

				🎯 Modo atual: ALWAYS_ALLOW
				🚀============================================================""");
	}

}
