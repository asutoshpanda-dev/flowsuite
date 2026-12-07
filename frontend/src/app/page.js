import Link from "next/link";

export default function HomePage() {
  return (
      <main className="mx-auto flex min-h-screen max-w-sm flex-col justify-center gap-4 p-6">
        <h1 className="text-3xl font-semibold">FlowSuite</h1>
        <Link href="/signup" className="rounded bg-black px-3 py-2 text-center text-white">
          Sign up
        </Link>
        <Link href="/login" className="rounded border px-3 py-2 text-center">
          Log in
        </Link>
      </main>
  );
}