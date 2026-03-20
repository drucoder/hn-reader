package letscode.hnreaderlc;

import letscode.hnreaderlc.api.HnClient;
import letscode.hnreaderlc.api.PostService;
import letscode.hnreaderlc.api.dto.HnItem;
import letscode.hnreaderlc.domain.Post;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Controller
@RequiredArgsConstructor
@Slf4j
public class HomeController {

    private static final int PAGE_SIZE = 10;

    private final HnClient hnClient;
    private final PostService postService;

    @GetMapping("/")
    public String index(
            @RequestParam(required = false, defaultValue = "1") int page,
            Model model) {

        // Если первая страница или параметр не указан - делаем запрос к API
        if (page == 1) {
            return handleApiRequest(model, page);
        }

        // Для остальных страниц - читаем из БД
        return handleDbRequest(model, page);
    }

    private String handleApiRequest(Model model, int page) {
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
            return paginateAndRender(cachedPosts, storyIds, page, model);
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

        List<Post> allPosts = Stream.concat(cachedPosts.stream(), postsToSave.stream())
                .sorted(Comparator.comparing(Post::getId).reversed())
                .collect(Collectors.toList());

        return paginateAndRender(allPosts, storyIds, page, model);
    }

    private String handleDbRequest(Model model, int page) {
        // Получаем все IDs из БД
        List<Post> allPosts = postService.findAll();
        List<Integer> allIds = allPosts.stream()
                .map(Post::getId)
                .collect(Collectors.toList());

        log.info("Loading page {} from database, total posts: {}", page, allIds.size());

        return paginateAndRender(allPosts, allIds, page, model);
    }

    private String paginateAndRender(List<Post> posts, List<Integer> allIds, int page, Model model) {
        int totalPosts = allIds.size();
        int totalPages = (int) Math.ceil((double) totalPosts / PAGE_SIZE);

        // Ограничиваем page
        if (page < 1) page = 1;
        if (page > totalPages && totalPages > 0) page = totalPages;

        int fromIndex = (page - 1) * PAGE_SIZE;

        List<Post> pagePosts = posts.stream()
                .sorted(Comparator.comparing(Post::getId).reversed())
                .skip(fromIndex)
                .limit(PAGE_SIZE)
                .toList();

        var items = pagePosts.stream()
                .map(postService::toDto)
                .collect(Collectors.toList());

        model.addAttribute("stories", items);
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", totalPages);
        model.addAttribute("pageSize", PAGE_SIZE);

        return "next/index";
    }
}
