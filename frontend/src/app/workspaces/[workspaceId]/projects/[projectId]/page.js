"use client";

import Link from "next/link";
import { useParams, useRouter } from "next/navigation";
import { Suspense, useEffect, useState } from "react";
import { api, clearTokens } from "@/lib/api";

const inputClass = "rounded border bg-white px-3 py-2 text-black";
const STATUSES = ["TODO", "IN_PROGRESS", "DONE"];
const STATUS_LABELS = { TODO: "To do", IN_PROGRESS: "In progress", DONE: "Done" };

function actionError(err) {
    const messages = {
        400: "That assignee isn't a member of this workspace.",
        403: "You don't have permission to do that.",
        404: "That task or project no longer exists.",
        409: "This project is archived, so its tasks can't be changed.",
    };
    return messages[err.status] || "Something went wrong. Please try again.";
}

function TasksContent() {
    const { workspaceId, projectId } = useParams();
    const router = useRouter();
    const base = `/api/workspaces/${workspaceId}`;

    const [members, setMembers] = useState([]);
    const [project, setProject] = useState(null);
    const [tasks, setTasks] = useState([]);
    const [error, setError] = useState("");
    const [loaded, setLoaded] = useState(false);
    const [newTask, setNewTask] = useState({ title: "", assigneeUserId: "", dueDate: "" });

    async function loadTasks() {
        setTasks(await api(`${base}/projects/${projectId}/tasks`, { auth: true }));
    }

    useEffect(() => {
        Promise.all([
            api(`${base}/members`, { auth: true }),
            api(`${base}/projects`, { auth: true }),
            api(`${base}/projects/${projectId}/tasks`, { auth: true }),
        ])
            .then(([memberList, projectList, taskList]) => {
                setMembers(memberList);
                setProject(projectList.find((p) => String(p.id) === String(projectId)) ?? null);
                setTasks(taskList);
                setLoaded(true);
            })
            .catch((err) => {
                if (err.status === 404) {
                    setError("This project doesn't exist, or you're not a member of its workspace.");
                    setLoaded(true);
                } else {
                    clearTokens();
                    router.replace("/login");
                }
            });
    }, [base, projectId, router]);

    // Runs a change, then reloads the task list. Errors are shown above the table.
    async function run(action) {
        setError("");
        try {
            await action();
            await loadTasks();
        } catch (err) {
            setError(actionError(err));
        }
    }

    function changeStatus(task, status) {
        return run(() =>
            api(`${base}/tasks/${task.id}/status`, { method: "PATCH", body: { status }, auth: true })
        );
    }

    function changeAssignee(task, value) {
        const assigneeUserId = value === "" ? null : Number(value);
        return run(() =>
            api(`${base}/tasks/${task.id}/assignee`, { method: "PATCH", body: { assigneeUserId }, auth: true })
        );
    }

    function changeDueDate(task, value) {
        const dueDate = value === "" ? null : value;
        return run(() =>
            api(`${base}/tasks/${task.id}/due-date`, { method: "PATCH", body: { dueDate }, auth: true })
        );
    }

    async function createTask(event) {
        event.preventDefault();
        setError("");
        try {
            await api(`${base}/projects/${projectId}/tasks`, {
                method: "POST",
                body: {
                    title: newTask.title.trim(),
                    assigneeUserId: newTask.assigneeUserId === "" ? null : Number(newTask.assigneeUserId),
                    dueDate: newTask.dueDate === "" ? null : newTask.dueDate,
                },
                auth: true,
            });
            setNewTask({ title: "", assigneeUserId: "", dueDate: "" });
            await loadTasks();
        } catch (err) {
            setError(actionError(err));
        }
    }

    if (!loaded) {
        return <main className="p-6">Loading...</main>;
    }

    if (!project) {
        return (
            <main className="mx-auto max-w-3xl p-6">
                <p className="text-red-600">{error || "Project not found."}</p>
                <Link href={`/workspaces/${workspaceId}/projects`} className="mt-4 block underline">
                    Back to projects
                </Link>
            </main>
        );
    }

    const locked = project.archived;

    return (
        <main className="mx-auto max-w-4xl p-6">
            <Link href={`/workspaces/${workspaceId}/projects`} className="text-sm underline">
                Back to projects
            </Link>

            <h1 className="mt-4 text-2xl font-semibold">
                {project.name} {locked && <span className="text-base text-gray-500">(archived)</span>}
            </h1>
            {error && <p className="mt-4 text-sm text-red-600">{error}</p>}

            {tasks.length === 0 && <p className="mt-6 text-sm">No tasks yet.</p>}

            {tasks.length > 0 && (
                <table className="mt-6 w-full text-left text-sm">
                    <thead>
                    <tr className="border-b">
                        <th className="py-2">Task</th>
                        <th>Status</th>
                        <th>Assignee</th>
                        <th>Due date</th>
                    </tr>
                    </thead>
                    <tbody>
                    {tasks.map((t) => (
                        <tr key={t.id} className="border-b align-top">
                            <td className="py-2">{t.title}</td>
                            <td>
                                <select
                                    className={inputClass}
                                    value={t.status}
                                    disabled={locked}
                                    onChange={(e) => changeStatus(t, e.target.value)}
                                >
                                    {STATUSES.map((s) => (
                                        <option key={s} value={s}>
                                            {STATUS_LABELS[s]}
                                        </option>
                                    ))}
                                </select>
                            </td>
                            <td>
                                <select
                                    className={inputClass}
                                    value={t.assigneeUserId ?? ""}
                                    disabled={locked}
                                    onChange={(e) => changeAssignee(t, e.target.value)}
                                >
                                    <option value="">Unassigned</option>
                                    {members.map((m) => (
                                        <option key={m.userId} value={m.userId}>
                                            {m.fullName}
                                        </option>
                                    ))}
                                    {t.assigneeUserId && !members.some((m) => m.userId === t.assigneeUserId) && (
                                        <option value={t.assigneeUserId}>Former member</option>
                                    )}
                                </select>
                            </td>
                            <td>
                                <input
                                    type="date"
                                    className={inputClass}
                                    value={t.dueDate ?? ""}
                                    disabled={locked}
                                    onChange={(e) => changeDueDate(t, e.target.value)}
                                />
                            </td>
                        </tr>
                    ))}
                    </tbody>
                </table>
            )}

            {!locked && (
                <form onSubmit={createTask} className="mt-8 grid gap-3 sm:grid-cols-4">
                    <input
                        className={inputClass}
                        required
                        maxLength={200}
                        placeholder="Task title"
                        value={newTask.title}
                        onChange={(e) => setNewTask((prev) => ({ ...prev, title: e.target.value }))}
                    />
                    <select
                        className={inputClass}
                        value={newTask.assigneeUserId}
                        onChange={(e) => setNewTask((prev) => ({ ...prev, assigneeUserId: e.target.value }))}
                    >
                        <option value="">Unassigned</option>
                        {members.map((m) => (
                            <option key={m.userId} value={m.userId}>
                                {m.fullName}
                            </option>
                        ))}
                    </select>
                    <input
                        type="date"
                        className={inputClass}
                        value={newTask.dueDate}
                        onChange={(e) => setNewTask((prev) => ({ ...prev, dueDate: e.target.value }))}
                    />
                    <button type="submit" className="rounded bg-black px-3 py-2 text-white">
                        Add task
                    </button>
                </form>
            )}
        </main>
    );
}

export default function TasksPage() {
    return (
        <Suspense fallback={<main className="p-6">Loading...</main>}>
            <TasksContent />
        </Suspense>
    );
}
