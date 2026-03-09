package letscode.hnreaderlc.api;

import letscode.hnreaderlc.api.dto.HnItem;
import letscode.hnreaderlc.domain.Post;
import letscode.hnreaderlc.domain.PostRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class PostService {

    private final PostRepository postRepository;

    /**
     * Преобразует DTO HnItem в сущность Post
     */
    public Post toEntity(HnItem dto) {
        if (dto == null) {
            return null;
        }

        return Post.builder()
                .id(dto.getId())
                .text(dto.getText())
                .by(dto.getBy())
                .score(dto.getScore())
                .time(dto.getTime())
                .title(dto.getTitle())
                .type(dto.getType())
                .url(dto.getUrl())
                .parent(dto.getParent())
                .descendants(dto.getDescendants())
                .build();
    }

    /**
     * Преобразует список DTO в список сущностей
     */
    public List<Post> toEntityList(List<HnItem> dtos) {
        if (dtos == null) {
            return List.of();
        }
        return dtos.stream()
                .map(this::toEntity)
                .collect(Collectors.toList());
    }

    /**
     * Преобразует сущность Post в DTO HnItem
     */
    public HnItem toDto(Post entity) {
        if (entity == null) {
            return null;
        }

        HnItem dto = new HnItem();
        dto.setId(entity.getId());
        dto.setText(entity.getText());
        dto.setBy(entity.getBy());
        dto.setScore(entity.getScore());
        dto.setTime(entity.getTime());
        dto.setTitle(entity.getTitle());
        dto.setType(entity.getType());
        dto.setUrl(entity.getUrl());
        dto.setParent(entity.getParent());
        dto.setDescendants(entity.getDescendants());
        return dto;
    }

    /**
     * Находит посты в БД по их IDs
     */
    public List<Post> findByIds(List<Integer> ids) {
        return postRepository.findByIdIn(ids);
    }

    /**
     * Асинхронно сохраняет посты в БД без блокировки
     */
    @Async
    @Transactional
    public void saveAsync(List<Post> posts) {
        if (posts == null || posts.isEmpty()) {
            return;
        }
        postRepository.saveAll(posts);
        log.info("Saved {} posts to database", posts.size());
    }

    /**
     * Получает посты с пагинацией из БД
     */
    public Page<Post> findPostsPaginated(List<Integer> ids, int page, int size) {
        PageRequest pageRequest = PageRequest.of(page - 1, size, Sort.by(Sort.Direction.DESC, "id"));
        return postRepository.findAllByIdIn(ids, pageRequest);
    }

    public List<Post> findAll() {
        return postRepository.findAll();
    }
}
