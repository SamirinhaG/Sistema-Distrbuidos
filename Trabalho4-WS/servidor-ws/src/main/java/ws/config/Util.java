package ws.config;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public class Util {
  public static ResponseStatusException err(int status, String msg) {
    return new ResponseStatusException(HttpStatus.valueOf(status), msg);
  }
}
