package com.example.auctionsystem;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.core.env.Environment;

import java.net.InetAddress;
import java.net.UnknownHostException;

@EnableAsync
@SpringBootApplication
public class AuctionsystemApplication {

	private static final Logger log = LoggerFactory.getLogger(AuctionsystemApplication.class);

	public static void main(String[] args) {
		SpringApplication.run(AuctionsystemApplication.class, args);
	}

	@EventListener(ApplicationReadyEvent.class)
	public void logStartupInfo(ApplicationReadyEvent event) {
		Environment env = event.getApplicationContext().getEnvironment();
		String protocol = "http";
		if (env.getProperty("server.ssl.key-store") != null) {
			protocol = "https";
		}
		String serverPort = env.getProperty("server.port", "8080");
		String contextPath = env.getProperty("server.servlet.context-path", "/");
		if (contextPath.equals("/")) {
			contextPath = "";
		}
		String hostAddress = "localhost";
		try {
			hostAddress = InetAddress.getLocalHost().getHostAddress();
		} catch (UnknownHostException e) {
			log.warn("Lỗi không thể xác định IP nội bộ", e);
		}

		String appName = env.getProperty("app.name", "AuctionSystem");
		String[] activeProfiles = env.getActiveProfiles();
		String profiles = activeProfiles.length == 0 ? String.join(",", env.getDefaultProfiles()) : String.join(",", activeProfiles);

		log.info("""

			-----------------------------------------------------------------------------------
				Ứng dụng '{}' đang chạy!
				- Truy cập cục bộ (Local): \t{}://localhost:{}{}
				- Truy cập mạng (Network): \t{}://{}:{}{}
				- Hồ sơ kích hoạt (Profile): \t{}
			-----------------------------------------------------------------------------------""",
				 appName,
				 protocol, serverPort, contextPath,
				 protocol, hostAddress, serverPort, contextPath,
				 profiles);
	}
}
