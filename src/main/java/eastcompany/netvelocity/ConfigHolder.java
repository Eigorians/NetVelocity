package eastcompany.netvelocity;

import org.spongepowered.configurate.objectmapping.ConfigSerializable;
import org.spongepowered.configurate.objectmapping.meta.Comment;

@ConfigSerializable
public class ConfigHolder {
    @Comment("プロキシの表示名を設定します")
    private String proxyName = "Proxy";

    public String getProxyName() {
        return proxyName;
    }
}