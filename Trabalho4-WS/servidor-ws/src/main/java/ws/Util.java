package ws;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

class Util {
  static ResponseStatusException err(int status, String msg) {
    return new ResponseStatusException(HttpStatus.valueOf(status), msg);
  }
}
