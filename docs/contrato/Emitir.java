import com.example.centralinventory.application.dto.EventDTO;
import com.example.centralinventory.domain.model.OperationEnum;
import org.apache.kafka.common.header.internals.RecordHeaders;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.kafka.support.serializer.JsonSerializer;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;

import static java.nio.charset.StandardCharsets.UTF_8;

class Emitir {
    public static void main(String[] args) throws Exception {
        var topic = "central-inventory-adjust";
        var rows = new ArrayList<String>();
        try (var keys = new StringSerializer(); var values = new JsonSerializer<EventDTO>()) {
            for (var sku : new String[]{"123", "A12", "00123"}) {
                for (var op : OperationEnum.values()) {
                    var dto = new EventDTO(sku, 2L, op);
                    var headers = new RecordHeaders();
                    var key = keys.serialize(topic, headers, dto.sku());
                    var json = values.serialize(topic, headers, dto);
                    var type = headers.lastHeader("__TypeId__");
                    if (headers.toArray().length != 1 || type == null) throw new AssertionError(headers);
                    rows.add(String.join("\t", new String(key, UTF_8), new String(type.value(), UTF_8),
                            new String(json, UTF_8)));
                }
            }
        }
        Files.write(Path.of("target/events.tsv"), rows);
    }
}
