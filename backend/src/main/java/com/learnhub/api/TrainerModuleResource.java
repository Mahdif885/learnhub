package com.learnhub.api;

import com.learnhub.dto.course.LessonDto;
import com.learnhub.dto.course.LessonRequest;
import com.learnhub.dto.course.ModuleDto;
import com.learnhub.dto.course.ModuleRequest;
import com.learnhub.dto.course.ReorderRequest;
import com.learnhub.dto.quiz.QuizEditorDto;
import com.learnhub.dto.quiz.QuizRequest;
import com.learnhub.security.CurrentUser;
import com.learnhub.service.CourseAuthoringService;
import com.learnhub.service.QuizAuthoringService;
import com.learnhub.service.QuizGeneratorService;
import com.learnhub.dto.quiz.GenerateQuestionsRequest;
import com.learnhub.dto.quiz.GeneratedQuestionsDto;
import jakarta.annotation.security.RolesAllowed;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.springframework.stereotype.Component;

/**
 * <pre>
 * PUT    /api/trainer/modules/{id}                rename / describe
 * DELETE /api/trainer/modules/{id}                delete with its lessons and quizzes
 * POST   /api/trainer/modules/{id}/lessons        add a lesson               -> 201
 * PUT    /api/trainer/modules/{id}/lessons/order  {ids: [...]}
 * POST   /api/trainer/modules/{id}/quizzes        add a quiz                 -> 201
 * POST   /api/trainer/modules/{id}/quiz-drafts    AI: draft questions from the module's lessons (not saved)
 * </pre>
 */
@Component
@Path("/trainer/modules")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@RolesAllowed({"FORMATEUR", "ADMIN"})
public class TrainerModuleResource {

    private final CourseAuthoringService authoring;
    private final QuizAuthoringService quizAuthoring;
    private final QuizGeneratorService generator;
    private final CurrentUser currentUser;

    public TrainerModuleResource(CourseAuthoringService authoring, QuizAuthoringService quizAuthoring,
                                 QuizGeneratorService generator, CurrentUser currentUser) {
        this.generator = generator;
        this.authoring = authoring;
        this.quizAuthoring = quizAuthoring;
        this.currentUser = currentUser;
    }

    @PUT
    @Path("/{id}")
    public ModuleDto update(@PathParam("id") Long id, @Valid @NotNull ModuleRequest request) {
        return authoring.updateModule(id, request, currentUser.get());
    }

    @DELETE
    @Path("/{id}")
    public Response delete(@PathParam("id") Long id) {
        authoring.deleteModule(id, currentUser.get());
        return Response.noContent().build();
    }

    @POST
    @Path("/{id}/lessons")
    public Response addLesson(@PathParam("id") Long id, @Valid @NotNull LessonRequest request) {
        LessonDto lesson = authoring.addLesson(id, request, currentUser.get());
        return Response.status(Response.Status.CREATED).entity(lesson).build();
    }

    @PUT
    @Path("/{id}/lessons/order")
    public ModuleDto reorderLessons(@PathParam("id") Long id, @Valid @NotNull ReorderRequest request) {
        return authoring.reorderLessons(id, request.ids(), currentUser.get());
    }

    @POST
    @Path("/{id}/quizzes")
    public Response addQuiz(@PathParam("id") Long id, @Valid @NotNull QuizRequest request) {
        QuizEditorDto quiz = quizAuthoring.create(id, request, currentUser.get());
        return Response.status(Response.Status.CREATED).entity(quiz).build();
    }

    @POST
    @Path("/{id}/quiz-drafts")
    @Consumes(MediaType.APPLICATION_JSON)
    public GeneratedQuestionsDto draftQuestions(@PathParam("id") Long id, @Valid @NotNull GenerateQuestionsRequest request) {
        return generator.generate(id, request, currentUser.get());
    }
}
