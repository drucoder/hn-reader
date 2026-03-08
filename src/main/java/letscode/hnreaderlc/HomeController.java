package letscode.hnreaderlc;

import letscode.hnreaderlc.api.HnClient;
import letscode.hnreaderlc.api.dto.HnItem;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

@Controller
public class HomeController {

    private final HnClient hnClient;

    public HomeController(HnClient hnClient) {
        this.hnClient = hnClient;
    }

    @GetMapping("/")
    public String index(Model model) {
        List<HnItem> topStories = hnClient.getTopStories()
                .take(100)
                .flatMapSequential(hnClient::getItem)
                .collectList()
                .block();

        model.addAttribute("stories", topStories);
        return "index";
    }
}
