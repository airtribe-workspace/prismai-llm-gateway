package com.prismai.gateway.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import jakarta.annotation.PostConstruct;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

@Component
public class GatewayConfig {
    private final ObjectMapper mapper;
    private final PrismProperties properties;
    private JsonNode root;
    private Map<String,Price> prices = new HashMap<>();
    public GatewayConfig(ObjectMapper mapper, PrismProperties properties){this.mapper=mapper;this.properties=properties;}
    @PostConstruct
    public void load() throws Exception {
        root=mapper.readTree(Files.readString(Path.of(properties.configFile())));
        JsonNode priceNode=mapper.readTree(Files.readString(Path.of(properties.pricingFile())));
        priceNode.fields().forEachRemaining(e -> {
            if(e.getValue().has("input_per_1m")) prices.put(e.getKey(),
                    new Price(e.getValue().get("input_per_1m").decimalValue(),e.getValue().get("output_per_1m").decimalValue()));
        });
    }
    public JsonNode root(){return root;}
    public Price price(String model){return prices.get(model);}
    public List<String> chain(String alias){
        JsonNode node=root.path("model_aliases").path(alias);
        List<String> result=new ArrayList<>();
        if(node.hasNonNull("primary")) result.add(node.get("primary").asText());
        node.path("fallbacks").forEach(n->result.add(n.asText()));
        return result;
    }
    public Provider providerFor(String model){
        for(JsonNode p:root.path("providers")){
            String name=p.path("name").asText();
            if(model.startsWith(name+"-")) return new Provider(name,p.path("base_url").asText(),p.path("api_key").asText());
        }
        return null;
    }
    public record Price(java.math.BigDecimal inputPerMillion,java.math.BigDecimal outputPerMillion){}
    public record Provider(String name,String baseUrl,String apiKey){}
}
