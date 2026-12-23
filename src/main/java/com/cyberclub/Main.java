package com.cyberclub;

import com.cyberclub.config.AppConfig;
import com.cyberclub.config.DatabaseConnectionFactory;
import com.cyberclub.config.DatabaseInitializer;
import com.cyberclub.dao.GamingSessionDao;
import com.cyberclub.dao.GamingZoneDao;
import com.cyberclub.dao.TariffDao;
import com.cyberclub.dao.UserDao;
import com.cyberclub.dao.WorkstationDao;
import com.cyberclub.security.AuthSessionManager;
import com.cyberclub.security.PasswordHasher;
import com.cyberclub.service.AuthService;
import com.cyberclub.service.GamingSessionService;
import com.cyberclub.service.GamingZoneService;
import com.cyberclub.service.TariffService;
import com.cyberclub.service.WorkstationService;
import com.cyberclub.web.ApiController;
import com.cyberclub.web.HttpHelper;
import com.cyberclub.web.JsonUtil;
import com.cyberclub.web.StaticFileHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.file.Path;
import java.util.concurrent.Executors;
import java.util.logging.Logger;

public class Main {
    private static final Logger LOGGER = Logger.getLogger(Main.class.getName());

    public static void main(String[] args) throws IOException {
        AppConfig config = new AppConfig(Path.of("config.properties"));
        DatabaseConnectionFactory connectionFactory = new DatabaseConnectionFactory(config);

        UserDao userDao = new UserDao(connectionFactory);
        GamingZoneDao zoneDao = new GamingZoneDao(connectionFactory);
        TariffDao tariffDao = new TariffDao(connectionFactory);
        WorkstationDao workstationDao = new WorkstationDao(connectionFactory);
        GamingSessionDao sessionDao = new GamingSessionDao(connectionFactory);

        PasswordHasher passwordHasher = new PasswordHasher();
        AuthSessionManager authSessionManager = new AuthSessionManager();

        DatabaseInitializer initializer = new DatabaseInitializer(
                connectionFactory, userDao, zoneDao, tariffDao, workstationDao, sessionDao, passwordHasher
        );
        initializer.initialize();

        AuthService authService = new AuthService(userDao, passwordHasher, authSessionManager);
        GamingZoneService zoneService = new GamingZoneService(zoneDao);
        TariffService tariffService = new TariffService(tariffDao);
        WorkstationService workstationService = new WorkstationService(workstationDao, zoneDao);
        GamingSessionService sessionService = new GamingSessionService(sessionDao, workstationDao, tariffDao);

        JsonUtil jsonUtil = new JsonUtil();
        HttpHelper httpHelper = new HttpHelper(jsonUtil.getGson());
        ApiController apiController = new ApiController(
                authService, zoneService, tariffService, workstationService, sessionService, httpHelper
        );

        HttpServer server = HttpServer.create(new InetSocketAddress(config.getServerPort()), 0);
        server.createContext("/api/", apiController);
        server.createContext("/", new StaticFileHandler());
        server.setExecutor(Executors.newFixedThreadPool(4));
        server.start();

        LOGGER.info("Сервер CyberClub запущен: http://localhost:" + config.getServerPort());
    }
}
