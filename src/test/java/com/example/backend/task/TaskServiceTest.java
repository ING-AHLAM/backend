package com.example.backend.task;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    @Mock
    private TaskRepository repository;

    @InjectMocks
    private TaskService service;

    @Test
    void createsTaskWithTrimmedTitle() {
        when(repository.save(any(Task.class))).thenAnswer(invocation -> invocation.getArgument(0));

        TaskResponse response = service.create(new TaskRequest("  Write the Dockerfile  "));

        assertThat(response.title()).isEqualTo("Write the Dockerfile");
        assertThat(response.completed()).isFalse();
        assertThat(response.createdAt()).isNotNull();
        verify(repository).save(any(Task.class));
    }

    @Test
    void updatesCompletionState() {
        Task task = new Task("Existing task");
        when(repository.findById(7L)).thenReturn(Optional.of(task));
        when(repository.save(task)).thenReturn(task);

        TaskResponse response = service.update(7L, new TaskUpdateRequest(null, true));

        assertThat(response.completed()).isTrue();
        assertThat(response.title()).isEqualTo("Existing task");
        verify(repository).save(task);
    }

    @Test
    void rejectsBlankTitleWhenUpdating() {
        Task task = new Task("Existing task");
        when(repository.findById(7L)).thenReturn(Optional.of(task));

        assertThatExceptionOfType(ResponseStatusException.class)
                .isThrownBy(() -> service.update(7L, new TaskUpdateRequest("   ", null)))
                .satisfies(exception -> assertThat(exception.getStatusCode())
                        .isEqualTo(HttpStatus.BAD_REQUEST));
        verify(repository, never()).save(any(Task.class));
    }

    @Test
    void throwsNotFoundForUnknownTask() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatExceptionOfType(ResponseStatusException.class)
                .isThrownBy(() -> service.delete(99L))
                .satisfies(exception -> assertThat(exception.getStatusCode())
                        .isEqualTo(HttpStatus.NOT_FOUND));
        verify(repository, never()).delete(any(Task.class));
    }
}
