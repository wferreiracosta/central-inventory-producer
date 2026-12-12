import com.example.centralinventory.application.dto.EventDTO;
import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import org.apache.kafka.common.errors.SerializationException;
import org.apache.kafka.common.header.internals.RecordHeaders;
import org.springframework.kafka.support.serializer.JsonDeserializer;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static java.nio.charset.StandardCharsets.UTF_8;

class Ler {
    public static void main(String[] args) throws Exception {
        try (var reader = new JsonDeserializer<EventDTO>()) {
            reader.configure(Map.of(JsonDeserializer.TRUSTED_PACKAGES, "*",
                    JsonDeserializer.VALUE_DEFAULT_TYPE, EventDTO.class.getName()), false);
            for (var row : Files.readAllLines(Path.of("target/events.tsv"))) {
                var fields = row.split("\t");
                var headers = new RecordHeaders();
                headers.add("__TypeId__", fields[1].getBytes(UTF_8));
                try {
                    var dto = reader.deserialize("central-inventory-adjust", headers, fields[2].getBytes(UTF_8));
                    System.out.println(row + "\t" + dto);
                } catch (SerializationException e) {
                    if (!(e.getCause() instanceof InvalidFormatException cause)) throw e;
                    System.out.println(row + "\tInvalidFormatException: " + cause.getPathReference());
                }
            }
        }
    }
}
