"use client";

import Link from "next/link";
import { useParams, useRouter } from "next/navigation";
import { Suspense, useEffect, useState } from "react";
import { api, clearTokens } from "@/lib/api";

const inputClass = "rounded border bg-white px-3 py-2 text-black";

function actionError(err) {
    const messages = {
        400: "That name isn't valid. Use 1 to 100 characters.",
        402: "Your plan's project limit is reached. Archive a project or upgrade your plan.",
        403: "You don't have permission to do that.",
        404: "That project no longer exists.",
        409: "This project is archived, so it can't be changed.",
    };
    return messages[err.status] || "Something went wrong. Please try again.";
}

function ProjectsContent() {
    const { workspaceId } = useParams();
    const router = useRouter();
    const base = `/api/workspaces/${workspaceId}`;

    const [me, setMe] = useState(null);
    const [members, setMembers] = useState([]);
    const [projects, setProjects] = useState([]);
    const [error, setError] = useState("");
    const [name, setName] = useState("");

    const myRole = members.find((m) => m.userId === me?.id)?.role;
    const canManage = myRole === "OWNER" || myRole === "ADMIN";

    async function loadProjects() {
        setProjects(await api(`${base}/projects`, { auth: true }));
    }

    useEffect(() => {
        Promise.all([
            api("/api/me", { auth: true }),
            api(`${base}/members`, { auth: true }),
            api(`${base}/projects`, { auth: true }),
        ])
            .then(([user, memberList, projectList]) => {
                setMe(user);
                setMembers(memberList);
                setProjects(projectList);
            })
            .catch((err) => {
                if (err.status === 404) {
                    setError("This workspace doesn't exist, or you're not a member of it.");
                } else {
                    clearTokens();
                    router.replace("/login");
                }
            });
    }, [base, router]);

    async function createProject(event) {
        event.preventDefault();
        setError("");
        try {
            await api(`${base}/projects`, { method: "POST", body: { name: name.trim() }, auth: true });
            setName("");
            await loadProjects();
        } catch (err) {
            setError(actionError(err));
        }
    }

    async function renameProject(project) {
        const newName = window.prompt("New project name", project.name);
        if (!newName || newName.trim() === "" || newName.trim() === project.name) return;
        setError("");
        try {
            await api(`${base}/projects/${project.id}`, {
                method: "PUT",
                body: { name: newName.trim() },
                auth: true,
            });
            await loadProjects();
        } catch (err) {
            setError(actionError(err));
        }
    }

    async function archiveProject(project) {
        if (!window.confirm(`Archive "${project.name}"? Its tasks can no longer be changed.`)) return;
        setError("");
        try {
            await api(`${base}/projects/${project.id}/archive`, { method: "POST", auth: true });
            await loadProjects();
        } catch (err) {
            setError(actionError(err));
        }
    }

    if (!me) {
        return (
            <main className="mx-auto max-w-3xl p-6">
                {error ? <p className="text-red-600">{error}</p> : "Loading..."}
                <Link href="/dashboard" className="mt-4 block underline">
                    Back to dashboard
                </Link>
            </main>
        );
    }

    return (
        <main className="mx-auto max-w-3xl p-6">
            <div className="flex items-center justify-between">
                <Link href="/dashboard" className="text-sm underline">
                    Back to dashboard
                </Link>
                {canManage && (
                    <Link href={`/workspaces/${workspaceId}/audit`} className="text-sm underline">
                        Audit log
                    </Link>
                )}
            </div>

            <h1 className="mt-4 text-2xl font-semibold">Projects</h1>
            {error && <p className="mt-4 text-sm text-red-600">{error}</p>}

            {projects.length === 0 && <p className="mt-6 text-sm">No projects yet.</p>}

            <ul className="mt-6 divide-y">
                {projects.map((p) => (
                    <li key={p.id} className="flex flex-wrap items-center justify-between gap-3 py-3">
                        <Link href={`/workspaces/${workspaceId}/projects/${p.id}`} className="font-medium underline">
                            {p.name}
                        </Link>
                        {p.archived && <span className="text-sm text-gray-500">(archived)</span>}
                        {canManage && !p.archived && (
                            <div className="flex gap-3 text-sm">
                                <button onClick={() => renameProject(p)} className="underline">
                                    Rename
                                </button>
                                <button onClick={() => archiveProject(p)} className="text-red-600 underline">
                                    Archive
                                </button>
                            </div>
                        )}
                    </li>
                ))}
            </ul>

            {canManage && (
                <form onSubmit={createProject} className="mt-8 flex flex-col gap-3 sm:flex-row">
                    <input
                        className={inputClass}
                        required
                        maxLength={100}
                        placeholder="New project name"
                        value={name}
                        onChange={(e) => setName(e.target.value)}
                    />
                    <button type="submit" className="rounded bg-black px-3 py-2 text-white">
                        Create project
                    </button>
                </form>
            )}
        </main>
    );
}

export default function ProjectsPage() {
    return (
        <Suspense fallback={<main className="p-6">Loading...</main>}>
            <ProjectsContent />
        </Suspense>
    );
}
