"use client";

import Link from "next/link";
import { useParams } from "next/navigation";
import { Suspense, useEffect, useState } from "react";
import { api, getTokens } from "@/lib/api";

const errorMessages = {
    400: "This invitation has expired or was already used.",
    401: "Please log in again, then open this link.",
    403: "This invitation was sent to a different email address. Log in with the invited email.",
    404: "This invitation doesn't exist.",
    409: "You're already a member of this workspace.",
    402: "This workspace has reached its member limit for its plan.",
};

function InviteContent() {
    const { token } = useParams();
    const [loggedIn, setLoggedIn] = useState(null); // null until the browser has been checked
    const [joining, setJoining] = useState(false);
    const [joined, setJoined] = useState(null);
    const [error, setError] = useState("");

    useEffect(() => {
        // Read the login state once, when the page loads
        // eslint-disable-next-line react-hooks/set-state-in-effect
        setLoggedIn(Boolean(getTokens().accessToken));
    }, []);

    async function acceptInvite() {
        setError("");
        setJoining(true);
        try {
            const result = await api("/api/invitations/accept", {
                method: "POST",
                body: { token },
                auth: true,
            });
            setJoined(result);
        } catch (err) {
            setError(errorMessages[err.status] || "Something went wrong. Please try again.");
        } finally {
            setJoining(false);
        }
    }

    if (loggedIn === null) return <main className="p-6">Loading...</main>;

    if (!loggedIn) {
        return (
            <main className="mx-auto flex min-h-screen max-w-sm flex-col justify-center gap-4 p-6">
                <h1 className="text-2xl font-semibold">You have been invited</h1>
                <p className="text-gray-600">
                    Log in or sign up with the invited email address to join the workspace.
                </p>
                <Link href={`/login?invite=${token}`} className="rounded border px-3 py-2 text-center">
                    Log in
                </Link>
                <Link href={`/signup?invite=${token}`} className="rounded bg-black px-3 py-2 text-center text-white">
                    Sign up
                </Link>
            </main>
        );
    }

    if (joined) {
        return (
            <main className="mx-auto flex min-h-screen max-w-sm flex-col justify-center gap-4 p-6">
                <h1 className="text-2xl font-semibold">You joined {joined.workspaceName}</h1>
                <p className="text-gray-600">Your role: {joined.role}</p>
                <Link href="/dashboard" className="rounded bg-black px-3 py-2 text-center text-white">
                    Go to dashboard
                </Link>
            </main>
        );
    }

    return (
        <main className="mx-auto flex min-h-screen max-w-sm flex-col justify-center gap-4 p-6">
            <h1 className="text-2xl font-semibold">Join workspace</h1>
            <p className="text-gray-600">Accept this invitation to join the workspace.</p>
            {error && <p className="text-sm text-red-600">{error}</p>}
            <button
                onClick={acceptInvite}
                disabled={joining}
                className="rounded bg-black px-3 py-2 text-white disabled:opacity-50"
            >
                {joining ? "Joining..." : "Accept invitation"}
            </button>
        </main>
    );
}

export default function InvitePage() {
    return (
        <Suspense fallback={<main className="p-6">Loading...</main>}>
            <InviteContent />
        </Suspense>
    );
}