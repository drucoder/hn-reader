package letscode.hnreaderlc;

import letscode.hnreaderlc.api.HnClient;
import letscode.hnreaderlc.api.PostService;
import letscode.hnreaderlc.api.dto.HnItem;
import letscode.hnreaderlc.domain.Post;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Controller
@RequiredArgsConstructor
@Slf4j
public class HomeController {

    private final HnClient hnClient;
    private final PostService postService;

    @GetMapping("/")
    public String index(Model model) {
        // Получаем IDs от API
        List<Integer> storyIds = hnClient.getTopStories()
                .take(100)
                .collectList()
                .block();

        // Запрашиваем сохранённые посты в БД
        List<Post> cachedPosts = postService.findByIds(storyIds);
        Set<Integer> cachedIds = cachedPosts.stream()
                .map(Post::getId)
                .collect(Collectors.toSet());

        // Определяем какие IDs не найдены в БД
        Set<Integer> missingIds = storyIds.stream()
                .filter(id -> !cachedIds.contains(id))
                .collect(Collectors.toSet());


        if (missingIds.isEmpty()) {
            // Все посты найдены в БД - используем их
            log.info("All {} posts found in cache", cachedPosts.size());
            var allItems = cachedPosts.stream()
                    .map(postService::toDto)
                    .collect(Collectors.toList());
            model.addAttribute("stories", allItems);
            return "index";
        }

        // Есть недостающие посты - загружаем их из API
        log.info("Loading {} missing posts from API", missingIds.size());

        List<HnItem> loadedItems = Flux.fromIterable(missingIds)
                .flatMapSequential(hnClient::getItem)
                .collectList()
                .block();

        // Асинхронно сохраняем загруженные посты в БД
        List<Post> postsToSave = postService.toEntityList(loadedItems);
        postService.saveAsync(postsToSave);

        var allItems = Stream.concat(cachedPosts.stream(), postsToSave.stream())
                .sorted(Comparator.comparing(Post::getId).reversed())
                .map(postService::toDto)
                .collect(Collectors.toList());

        model.addAttribute("stories", allItems);
        return "index";
    }
}
