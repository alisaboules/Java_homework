package Homework3;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.logging.Logger;

public class CsvAddressParser implements AddressParser {

  private static final Logger LOG = Logger.getLogger(CsvAddressParser.class.getName());
  private static final char DELIMITER = ';';
  private static final int COLUMNS = 4;

  @Override
  public void parse(Path file, Consumer<Address> consumer) throws IOException {
    try (var reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
      String header = reader.readLine();
      if (header == null) {
        return;
      }
      validateHeader(header);

      int lineNo = 1;
      String line;
      while ((line = reader.readLine()) != null) {
        lineNo++;
        if (line.isBlank()) {
          continue;
        }

        Address address;
        try {
          address = parseLine(line);
        } catch (IllegalArgumentException e) {
          LOG.warning("Строка " + lineNo + " пропущена (" + e.getMessage() + "): " + line);
          continue;
        }
        consumer.accept(address);
      }
    }
  }

  private static void validateHeader(String header) throws IOException {
    if (header.startsWith("\uFEFF")) {
      header = header.substring(1);
    }
    try {
      if (splitLine(header).size() != COLUMNS) {
        throw new IOException(
            "Неверный заголовок CSV (ожидается " + COLUMNS + " столбца): " + header);
      }
    } catch (IllegalArgumentException e) {
      throw new IOException("Неверный заголовок CSV: " + header, e);
    }
  }

  private static Address parseLine(String line) {
    List<String> parts = splitLine(line);
    if (parts.size() != COLUMNS) {
      throw new IllegalArgumentException(
          "ожидалось " + COLUMNS + " поля, получено " + parts.size());
    }
    int house = Integer.parseInt(parts.get(2));
    int floor = Integer.parseInt(parts.get(3));
    return new Address(parts.get(0), parts.get(1), house, floor);
  }

  private static List<String> splitLine(String line) {
    List<String> fields = new ArrayList<>();
    StringBuilder cur = new StringBuilder();
    boolean inQuotes = false;

    for (int i = 0; i < line.length(); i++) {
      char c = line.charAt(i);
      if (inQuotes) {
        if (c == '"') {
          if (i + 1 < line.length() && line.charAt(i + 1) == '"') {
            cur.append('"');
            i++;
          } else {
            inQuotes = false;
          }
        } else {
          cur.append(c);
        }
      } else if (c == '"') {
        inQuotes = true;
      } else if (c == DELIMITER) {
        fields.add(cur.toString().trim());
        cur.setLength(0);
      } else {
        cur.append(c);
      }
    }
    if (inQuotes) {
      throw new IllegalArgumentException("незакрытая кавычка");
    }
    fields.add(cur.toString().trim());
    return fields;
  }
}
