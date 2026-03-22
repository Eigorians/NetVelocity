package eastcompany.netvelocity;

import com.google.common.io.ByteArrayDataInput;
import com.google.common.io.ByteArrayDataOutput;
import com.google.common.io.ByteStreams;
import com.google.inject.Inject;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.PluginMessageEvent;
import com.velocitypowered.api.event.player.ServerPostConnectEvent;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.plugin.Plugin;
import com.velocitypowered.api.plugin.annotation.DataDirectory;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.messages.MinecraftChannelIdentifier;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.slf4j.Logger;
import org.spongepowered.configurate.CommentedConfigurationNode;
import org.spongepowered.configurate.loader.ParsingException;
import org.spongepowered.configurate.yaml.YamlConfigurationLoader;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

@Plugin(id = "netchatvelocity", name = "NetChatVelocity", version = "1.0-SNAPSHOT")
public class NetVelocity {

    private final ProxyServer proxy;
    private final Logger logger;
    private final Path dataDirectory;
    private ConfigHolder config; // 設定保持クラス
    private YamlConfigurationLoader loader;

    public static final MinecraftChannelIdentifier PROXY_IDENTIFIER =
            MinecraftChannelIdentifier.from("eastcompany:proxy_info");

    @Inject
    public NetVelocity(ProxyServer proxy, Logger logger, @DataDirectory Path dataDirectory) {
        this.proxy = proxy;
        this.logger = logger;
        this.dataDirectory = dataDirectory;
    }

    @Subscribe
    public void onProxyInitialization(ProxyInitializeEvent event) {
        loadConfig();

        // チャンネルの登録
        proxy.getChannelRegistrar().register(PROXY_IDENTIFIER);

        // ★ ここで読み込まれた名前をログに出力
        if (config != null) {
            logger.info("==========================================");
            logger.info(" NetChatVelocity has started!");
            logger.info(" Current Proxy Name: {}", config.getProxyName());
            logger.info("==========================================");
        } else {
            logger.error("Failed to load configuration!");
        }
    }

    private void loadConfig() {
        Path configFile = dataDirectory.resolve("config.yml");

        // ディレクトリ作成
        if (Files.notExists(dataDirectory)) {
            try {
                Files.createDirectories(dataDirectory);
            } catch (IOException e) {
                logger.error("Could not create directory", e);
            }
        }

        // 默认ファイルのコピー
        if (Files.notExists(configFile)) {
            try (InputStream in = getClass().getResourceAsStream("/config.yml")) {
                if (in != null) {
                    Files.copy(in, configFile);
                } else {
                    // 默认ファイルがない場合は空のファイルを作成
                    Files.createFile(configFile);
                }
            } catch (IOException e) {
                logger.error("Could not copy default config", e);
            }
        }

        // Configurate Loaderの設定
        this.loader = YamlConfigurationLoader.builder()
                .path(configFile)
                .build();

        try {
            CommentedConfigurationNode root = loader.load();
            // クラスにマッピング
            this.config = root.get(ConfigHolder.class);

            // 初回ロード時にファイルに欠けている項目があれば補完して保存
            if (this.config == null) {
                this.config = new ConfigHolder();
            }
            root.set(ConfigHolder.class, this.config);
            loader.save(root);

        } catch (ParsingException e) {
            logger.error("Config load failed, using defaults", e);
            this.config = new ConfigHolder();
        } catch (IOException e) {
            logger.error("Could not save config", e);
        }
    }
    @Subscribe
    public void onServerPostConnect(ServerPostConnectEvent event) {
        String nameToSend = config.getProxyName();
        java.util.UUID playerUuid = event.getPlayer().getUniqueId();

        proxy.getScheduler().buildTask(this, () -> {
            event.getPlayer().getCurrentServer().ifPresent(server -> {
                ByteArrayDataOutput out = ByteStreams.newDataOutput();
                out.writeUTF("PROXY_INFO");
                out.writeUTF(nameToSend);
                out.writeUTF(playerUuid.toString());

                server.sendPluginMessage(PROXY_IDENTIFIER, out.toByteArray());
            });
        }).delay(java.time.Duration.ofMillis(500)).schedule();
    }

}